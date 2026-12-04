package com.javaboard.controller.admin;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.audit.AdminAccessLogView;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.service.settings.ServiceTimeZone;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.javaboard.support.TestHtml.unversioned;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The dashboard, the audit log page, the shared admin layout and signing out. */
class AdminDashboardAndAuditLogTest extends AdminWebTestSupport {

    @Test
    void adminLayoutHighlightsTheCurrentMenuAndShowsTheSignedInUser() throws Exception {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-admin");

            Map<String, String> pages = Map.of(PAGE, "/admin/settings", "/admin/dashboard", "/admin/dashboard",
                    "/admin/audit-logs", "/admin/audit-logs");
            for (var entry : pages.entrySet()) {
                var page = client.send(htmlRequest(entry.getKey()).build(), HttpResponse.BodyHandlers.ofString());
                assertThat(page.statusCode()).isEqualTo(200);
                assertThat(unversioned(page.body())).contains("/admin/common-ui/admin.css", "javaboard <span class=\"text-indigo-600\">Admin</span>",
                        ">test-admin</span>",
                        "href=\"/admin/dashboard\"", "href=\"/admin/settings\"", "href=\"/admin/audit-logs\"");
                var links = Pattern.compile("<a href=\"(/admin/[^\"]+)\"([^>]*)>").matcher(page.body());
                var highlighted = new java.util.ArrayList<String>();
                while (links.find()) {
                    if (Pattern.compile("class=\"[^\"]*\\bactive\\b").matcher(links.group(2)).find()) {
                        assertThat(links.group(2)).contains("aria-current=\"page\"");
                        highlighted.add(links.group(1));
                    }
                }
                assertThat(highlighted).containsExactly(entry.getValue());
            }
        }
    }

    @Test
    void logoutFormSendsCsrfTokenAndEndsTheSession() throws Exception {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-admin");
            var page = client.send(htmlRequest(PAGE).build(), HttpResponse.BodyHandlers.ofString());
            var form = Pattern.compile("<form class=\"logout\" method=\"post\" action=\"/admin/logout\">\\s*"
                    + "<input type=\"hidden\" name=\"_csrf\" value=\"([^\"]+)\"").matcher(page.body());
            assertThat(form.find()).isTrue();

            var logout = client.send(htmlRequest("/admin/logout")
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "_csrf=" + URLEncoder.encode(form.group(1), StandardCharsets.UTF_8)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertThat(logout.statusCode()).isEqualTo(302);
            assertThat(logout.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                    assertThat(value).endsWith("/admin/login?logout"));

            var afterLogout = client.send(htmlRequest(PAGE).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(afterLogout.statusCode()).isEqualTo(302);
            assertThat(afterLogout.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                    assertThat(value).endsWith("/admin/login"));
        }
    }

    @Test
    void auditLogPageListsNewestFirstWithBadgesAndFormattedTime() throws Exception {
        var success = auditRepository.save(new AdminAccessLog(admin.getUser(), admin, "SITE_SETTING_UPDATE", "PUT",
                "/api/admin/settings", "SITE_SETTING", "site.audit-view", true, "10.0.0.1", "test-agent",
                "username=test-admin"));
        var failure = auditRepository.save(new AdminAccessLog(null, null, "LOGIN_FAILURE", null,
                "/login", null, null, false, "10.0.0.2", "test-agent", "BAD_CREDENTIALS"));
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-admin");
            var page = client.send(htmlRequest("/admin/audit-logs").build(), HttpResponse.BodyHandlers.ofString());

            assertThat(page.statusCode()).isEqualTo(200);
            var html = page.body();
            assertThat(html).contains("감사 로그", "<th scope=\"col\" class=\"px-4 py-3\">작업 구분</th>",
                    "전체 " + auditRepository.count() + "건");
            var format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(serviceTimeZone.zone());
            // The failure was saved last, so it is listed first; it has no account but shows its reason.
            assertThat(html).containsSubsequence(
                    ">" + failure.getId() + "</td>", "text-slate-400", "—",
                    "bg-amber-50", ">LOGIN_FAILURE</span>", ">/login</div>", ">10.0.0.2</td>",
                    "bg-red-100", ">실패</span>", ">BAD_CREDENTIALS</div>", ">" + format.format(failure.getCreatedAt()) + "</td>",
                    ">" + success.getId() + "</td>", ">test-admin</span>",
                    "bg-indigo-50", ">SITE_SETTING_UPDATE</span>", ">10.0.0.1</td>",
                    "bg-green-100", ">성공</span>", ">" + format.format(success.getCreatedAt()) + "</td>");
            assertThat(Pattern.compile("<td[^>]*>(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})</td>").matcher(html).find())
                    .isTrue();
            // The success detail ("username=...") is not shown as a failure reason.
            assertThat(html).doesNotContain("username=test-admin");
        } finally {
            auditRepository.deleteAll(List.of(success, failure));
        }
    }

    @Test
    void auditTimesFollowTheServiceTimeZoneSettingNotTheServerZone() throws Exception {
        var original = repository.findById(ServiceTimeZone.KEY).map(SiteSetting::getSettingValue).orElse(null);
        var log = auditRepository.save(new AdminAccessLog(null, null, "LOGIN_FAILURE", null,
                "/login", null, null, false, "10.0.0.3", "test-agent", "BAD_CREDENTIALS"));
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-admin");
            // A zone other than the server's, so the check cannot pass by accident.
            var zone = ZoneId.systemDefault().getId().equals("Pacific/Kiritimati") ? "America/Adak" : "Pacific/Kiritimati";
            var saved = client.send(request(PATH).header("X-XSRF-TOKEN", csrfToken(cookies))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .PUT(HttpRequest.BodyPublishers.ofString("""
                            {"settingKey":"site.time_zone","settingValue":"%s","valueType":"STRING"}
                            """.formatted(zone))).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(saved.statusCode()).as(saved.body()).isEqualTo(200);

            var html = client.send(htmlRequest("/admin/audit-logs").build(), HttpResponse.BodyHandlers.ofString()).body();
            var format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            assertThat(html).contains("서비스 시간대(" + zone + ") 기준",
                    ">" + format.withZone(ZoneId.of(zone)).format(log.getCreatedAt()) + "</td>");
            assertThat(html).doesNotContain(">" + format.withZone(ZoneId.systemDefault()).format(log.getCreatedAt()) + "</td>");
        } finally {
            auditRepository.delete(log);
            restoreTimeZone(original);
        }
    }

    @Test
    void auditLogsArePagedTwentyPerPageNewestFirst() {
        var saved = new java.util.ArrayList<AdminAccessLog>();
        for (int i = 0; i < 25; i++) {
            saved.add(auditRepository.save(new AdminAccessLog(null, null, "ACCESS_DENIED", null,
                    "/admin/**", null, null, false, "10.0.1." + i, null, "INSUFFICIENT_PRIVILEGE")));
        }
        try {
            var newestFirst = saved.reversed().stream().map(AdminAccessLog::getId).toList();
            var first = auditLogs.findPage(1);
            assertThat(first.getSize()).isEqualTo(AdminListSettings.DEFAULT_PAGE_SIZE).isEqualTo(20);
            assertThat(first.getTotalElements()).isEqualTo(auditRepository.count());
            assertThat(first.getContent()).extracting(AdminAccessLogView::id).containsExactlyElementsOf(newestFirst.subList(0, 20));
            assertThat(auditLogs.findPage(2).getContent()).extracting(AdminAccessLogView::id)
                    .startsWith(newestFirst.subList(20, 25).toArray(Long[]::new));
            assertThat(auditLogs.findPage(0).getNumber()).isZero();
            assertThat(auditLogs.findPage(-3).getNumber()).isZero();
        } finally {
            auditRepository.deleteAll(saved);
        }
    }

    @Test
    void auditLogPageSizeFollowsTheAdminPageSizeSetting() throws Exception {
        var setting = repository.findById(AdminListSettings.PAGE_SIZE_KEY).orElseThrow();
        String original = setting.getSettingValue();
        var saved = new java.util.ArrayList<AdminAccessLog>();
        for (int i = 0; i < 6; i++) {
            saved.add(auditRepository.save(new AdminAccessLog(null, null, "ACCESS_DENIED", null,
                    "/admin/**", null, null, false, "10.0.2." + i, null, "INSUFFICIENT_PRIVILEGE")));
        }
        try {
            Map<String, Integer> expected = Map.of("5", 5, " 7 ", 7, "0", 1, "-4", 1, "1000", 100,
                    "abc", 20, "", 20, "99999999999", 100);
            for (var entry : expected.entrySet()) {
                setting.setSettingValue(entry.getKey());
                repository.save(setting);
                assertThat(auditLogs.findPage(1).getSize()).as("admin.page_size=%s", entry.getKey())
                        .isEqualTo(entry.getValue());
            }

            setting.setSettingValue("5");
            repository.save(setting);
            var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
                login(client, "test-admin");
                var page = client.send(htmlRequest("/admin/audit-logs").build(), HttpResponse.BodyHandlers.ofString());
                assertThat(page.statusCode()).isEqualTo(200);
                assertThat(Pattern.compile("class=\"audit-row ").matcher(page.body()).results().count()).isEqualTo(5);

                // With 5 rows per page there are at least 2 pages: page 1 is current, with links to page 2 and "다음".
                int totalPages = (int) Math.ceil(auditRepository.count() / 5.0);
                assertThat(page.body()).contains("aria-current=\"page\" class=\"page-current", ">1</span>",
                        "href=\"/admin/audit-logs?page=2\"", "rel=\"next\"");
                assertThat(page.body()).containsPattern("aria-disabled=\"true\"\\s+class=\"page-prev");

                // A page past the end shows the last page instead of an empty table.
                var beyond = client.send(htmlRequest("/admin/audit-logs?page=9999").build(),
                        HttpResponse.BodyHandlers.ofString());
                assertThat(beyond.statusCode()).isEqualTo(200);
                assertThat(beyond.body()).contains(">" + totalPages + "</span>", "class=\"audit-row ")
                        .doesNotContain("표시할 감사 로그가 없습니다.");
            }
        } finally {
            setting.setSettingValue(original);
            repository.save(setting);
            auditRepository.deleteAll(saved);
        }
    }

    @Test
    void loginLandsOnTheDashboard() throws Exception {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            var loginPage = client.send(htmlRequest("/admin/login").build(), HttpResponse.BodyHandlers.ofString());
            var response = submitLogin(client, "/admin/login", loginPage.body(), "test-admin", "test-password");
            assertThat(response.statusCode()).isEqualTo(302);
            var location = URI.create(response.headers().firstValue(HttpHeaders.LOCATION).orElseThrow());
            assertThat(location.getPath()).isEqualTo(DASHBOARD);

            var dashboard = client.send(htmlRequest(location.getPath()).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(dashboard.statusCode()).isEqualTo(200);
            assertThat(dashboard.body()).contains("<title>대시보드 | Javaboard</title>", "님, 환영합니다.");

            // Who signed in and from where, without credentials or request data.
            var audit = auditRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).getFirst();
            assertThat(audit.getAction()).isEqualTo("ADMIN_LOGIN_SUCCESS");
            assertThat(audit.getSuccess()).isTrue();
            assertThat(audit.getHttpMethod()).isEqualTo("POST");
            assertThat(audit.getPath()).isEqualTo("/admin/login");
            assertThat(audit.getUser().getId()).isEqualTo(admin.getUser().getId());
            assertThat(audit.getAdminUser().getId()).isEqualTo(admin.getId());
            assertThat(audit.getIpAddress()).isEqualTo("127.0.0.1");
            assertThat(audit.getUserAgent()).isEqualTo("Javaboard-Integration-Test");
            assertThat(audit.getDetail()).isNull();
            assertThat(audit.getTargetType()).isNull();
            assertThat(audit.getTargetId()).isNull();

            var logs = client.send(htmlRequest("/admin/audit-logs").build(), HttpResponse.BodyHandlers.ofString());
            assertThat(logs.body()).containsSubsequence(">test-admin<", ">ADMIN_LOGIN_SUCCESS</span>", ">/admin/login</div>");
        }
    }

    @Test
    void auditLogExplainsAMissingAccountByOutcome() throws Exception {
        // A purged member's rows keep the outcome but lose the account link.
        var purged = auditRepository.save(new AdminAccessLog(null, null, "LOGIN_SUCCESS", "POST",
                "/login", null, null, true, "10.0.4.1", null, null));
        var failure = auditRepository.save(new AdminAccessLog(null, null, "LOGIN_FAILURE", null,
                "/login", null, null, false, "10.0.4.2", null, "BAD_CREDENTIALS"));
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-admin");
            var html = client.send(htmlRequest("/admin/audit-logs").build(), HttpResponse.BodyHandlers.ofString()).body();
            assertThat(html).containsSubsequence(
                    "title=\"실패 이력에는 계정을 기록하지 않습니다\"", ">10.0.4.2</td>",
                    "title=\"완전 삭제된 회원이라 계정 정보가 없습니다\"", ">10.0.4.1</td>");
        } finally {
            auditRepository.deleteAll(List.of(purged, failure));
        }
    }

    @Test
    void dashboardShowsSummaryCountsAndRecentLogs() throws Exception {
        var success = auditRepository.save(new AdminAccessLog(admin.getUser(), admin, "SITE_SETTING_UPDATE", "PUT",
                "/api/admin/settings", "SITE_SETTING", "site.dashboard", true, "10.0.3.1", null, "username=test-admin"));
        var failure = auditRepository.save(new AdminAccessLog(null, null, "LOGIN_FAILURE", null,
                "/login", null, null, false, "10.0.3.2", null, "BAD_CREDENTIALS"));
        var old = auditRepository.save(new AdminAccessLog(null, null, "ACCESS_DENIED", null,
                "/admin/**", null, null, false, "10.0.3.3", null, "INSUFFICIENT_PRIVILEGE"));
        // Move one failure outside the 24-hour window.
        jdbcTemplate.update("UPDATE admin_access_logs SET created_at = ? WHERE id = ?",
                java.sql.Timestamp.from(Instant.now().minus(Duration.ofDays(2))), old.getId());
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-admin");
            var page = client.send(htmlRequest(DASHBOARD).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(page.statusCode()).isEqualTo(200);
            var html = page.body();

            var since = Instant.now().minus(Duration.ofHours(24));
            var logs = auditRepository.findAll();
            long recentSuccess = logs.stream().filter(log -> log.getSuccess() && !log.getCreatedAt().isBefore(since)).count();
            long recentFailure = logs.stream().filter(log -> !log.getSuccess() && !log.getCreatedAt().isBefore(since)).count();
            assertThat(logs.stream().filter(log -> log.getId().equals(old.getId())).findFirst().orElseThrow()
                    .getCreatedAt()).isBefore(since);
            assertThat(statValue(html, "stat-settings")).isEqualTo(repository.count());
            assertThat(statValue(html, "stat-audit")).isEqualTo(logs.size());
            assertThat(statValue(html, "stat-success")).isEqualTo(recentSuccess).isPositive();
            assertThat(statValue(html, "stat-failure")).isEqualTo(recentFailure).isPositive();

            var items = Pattern.compile("<li class=\"recent-log .*?</li>", Pattern.DOTALL).matcher(html).results()
                    .map(java.util.regex.MatchResult::group).toList();
            assertThat(items).hasSizeBetween(3, 5);
            // The sign-in above is the newest log.
            assertThat(items.get(0)).contains(">ADMIN_LOGIN_SUCCESS</span>", ">성공</span>", ">test-admin</span>");
            assertThat(items.get(1)).contains(">LOGIN_FAILURE</span>", ">실패</span>", ">BAD_CREDENTIALS</span>");
            assertThat(items.get(2)).contains(">SITE_SETTING_UPDATE</span>", ">성공</span>", ">test-admin</span>");
            assertThat(html).contains("href=\"/admin/settings\"", "href=\"/admin/audit-logs\"")
                    .doesNotContain("username=test-admin");
        } finally {
            auditRepository.deleteAll(List.of(success, failure, old));
        }
    }

    @Test
    void dashboardRequiresAnActiveAdministrator() throws Exception {
        var anonymous = send(htmlRequest(DASHBOARD));
        assertThat(anonymous.statusCode()).isEqualTo(302);
        assertThat(anonymous.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(value).endsWith("/admin/login"));
        for (String username : List.of("test-member", "test-inactive-admin")) {
            var denied = send(request(DASHBOARD, username).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE));
            assertThat(denied.statusCode()).isEqualTo(403);
        }
        var member = org.springframework.security.core.userdetails.User.withUsername("test-member")
                .password("unused").roles("USER").build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(member, null, member.getAuthorities()));
        SecurityContextHolder.setContext(context);
        try {
            assertThatThrownBy(() -> dashboardController.dashboard(new org.springframework.ui.ExtendedModelMap()))
                    .isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void auditLogPageRequiresAnActiveAdministrator() throws Exception {
        var anonymous = send(htmlRequest("/admin/audit-logs"));
        assertThat(anonymous.statusCode()).isEqualTo(302);
        assertThat(anonymous.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(value).endsWith("/admin/login"));
        for (String username : List.of("test-member", "test-inactive-admin")) {
            var denied = send(request("/admin/audit-logs", username).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE));
            assertThat(denied.statusCode()).isEqualTo(403);
        }

        var member = org.springframework.security.core.userdetails.User.withUsername("test-member")
                .password("unused").roles("USER").build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(member, null, member.getAuthorities()));
        SecurityContextHolder.setContext(context);
        try {
            assertThatThrownBy(() -> auditLogController.auditLogs(1, new org.springframework.ui.ExtendedModelMap()))
                    .isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
