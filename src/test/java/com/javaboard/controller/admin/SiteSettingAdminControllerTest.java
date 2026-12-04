package com.javaboard.controller.admin;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.audit.AdminAccessLogView;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.service.settings.SiteSettingService;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.InetAddress;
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
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.javaboard.support.TestHtml.unversioned;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-settings-test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SiteSettingAdminControllerTest {

    /** Each form sign-in records LOGIN_SUCCESS; drop those so audit rows do not build up across tests. */
    @AfterEach
    void deleteLoginAudits() {
        jdbcTemplate.update("DELETE FROM admin_access_logs WHERE action = 'LOGIN_SUCCESS'");
    }

    private static final String PATH = "/api/admin/settings";
    private static final String PAGE = "/admin/settings";
    private static final String DASHBOARD = "/admin/dashboard";
    private static final String PUT_BODY = """
            {"settingKey":"site.put-test","settingValue":"","valueType":"STRING","description":"New setting"}
            """;

    @LocalServerPort
    private int port;

    @Autowired
    private SiteSettingRepository repository;

    @MockitoSpyBean
    private AdminAccessLogRepository auditRepository;

    @Autowired
    private AdminAccessLogService auditService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private SiteSettingAdminController controller;

    @Autowired
    private AdminAuditLogController auditLogController;

    @Autowired
    private AdminDashboardController dashboardController;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private SiteSettingService service;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private AdminUser admin;

    @BeforeAll
    void seedDatabaseAccounts() {
        String hash = passwordEncoder.encode("test-password");
        admin = saveAdmin("test-admin", hash, "ADMIN", "ACTIVE", true);
        saveAdmin("test-super-admin", hash, "SUPER_ADMIN", "ACTIVE", true);
        saveAdmin("test-inactive-admin", hash, "ADMIN", "ACTIVE", false);
        saveAdmin("test-session-admin", hash, "ADMIN", "ACTIVE", true);
        saveAdmin("test-disabled-user", hash, "ADMIN", "DISABLED", true);
        userRepository.save(new com.javaboard.domain.member.User("test-member", hash));
    }

    private AdminUser saveAdmin(String username, String hash, String role, String status, boolean active) {
        var user = new com.javaboard.domain.member.User(username, hash);
        user.setStatus(status);
        var account = new AdminUser(userRepository.save(user), role);
        account.setIsActive(active);
        return adminUserRepository.save(account);
    }

    @Test
    void adminCanReadAllStoredSettingsAsJson() throws Exception {
        SiteSetting custom = repository.save(new SiteSetting("site.custom", "custom value", "STRING", "Custom setting"));

        var response = get(PATH, "test-admin");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(value ->
                assertThat(value).startsWith("application/json"));
        var json = JsonPath.parse(response.body());
        List<String> keys = json.read("$[*].settingKey");
        assertThat(keys).containsExactly("admin.page_size", "analytics.script", "point.enabled", "site.custom", "site.description",
                "site.title");
        Map<String, Object> item = json.read("$[3]");
        assertThat(item).containsOnlyKeys("settingKey", "settingValue", "valueType", "description", "updatedAt")
                .containsEntry("settingKey", "site.custom")
                .containsEntry("settingValue", "custom value")
                .containsEntry("valueType", "STRING")
                .containsEntry("description", "Custom setting");
        assertThat(Instant.parse((String) item.get("updatedAt"))).isEqualTo(
                repository.findById(custom.getSettingKey()).orElseThrow().getUpdatedAt());
    }

    @Test
    void regularUserIsForbidden() throws Exception {
        var problem = assertProblem(get(PATH, "test-member"), 403, "요청에 대한 접근이 거부되었습니다.");
        assertThat(problem.read("$.title", String.class)).isEqualTo("Forbidden");
        assertThat(get("/api/admin/not-mapped", "test-member").statusCode()).isEqualTo(403);
    }

    @Test
    void inactiveAdminHasNoAccessToAdminApi() throws Exception {
        assertProblem(get(PATH, "test-inactive-admin"), 403, "요청에 대한 접근이 거부되었습니다.");
        assertProblem(put("test-inactive-admin", PUT_BODY, true), 403, "요청에 대한 접근이 거부되었습니다.");
        assertThat(repository.existsById("site.put-test")).isFalse();
    }

    @Test
    void superAdminCanAccessTheSettingsApi() throws Exception {
        assertThat(get(PATH, "test-super-admin").statusCode()).isEqualTo(200);
    }

    @Test
    void existingBrowserSessionLosesAdminAccessWhenAdminIsDeactivated() throws Exception {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            login(client, "test-session-admin");

            var settings = request(PATH, null).build();
            var page = request(PAGE, null).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE).build();
            assertThat(client.send(settings, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);
            assertThat(client.send(page, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);

            var user = userRepository.findByUsername("test-session-admin").orElseThrow();
            var account = adminUserRepository.findByUser_Id(user.getId()).orElseThrow();
            account.setIsActive(false);
            adminUserRepository.save(account);

            assertProblem(client.send(settings, HttpResponse.BodyHandlers.ofString()), 403, "요청에 대한 접근이 거부되었습니다.");
            assertThat(client.send(page, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(403);
        }
    }

    @Test
    void settingsPageRequiresAnActiveAdministrator() throws Exception {
        var anonymous = send(request(PAGE, null).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE));
        assertThat(anonymous.statusCode()).isEqualTo(302);
        assertThat(anonymous.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(value).endsWith("/login"));
        assertThat(get(PAGE, "test-member").statusCode()).isEqualTo(403);
        assertThat(get(PAGE, "test-inactive-admin").statusCode()).isEqualTo(403);
    }

    @Test
    void adminPageServesAssetsAndSessionCanSaveWithCsrf() throws Exception {
        String key = "site.ui-test";
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            assertThat(client.send(htmlRequest("/").build(), HttpResponse.BodyHandlers.ofString()).statusCode())
                    .isEqualTo(302);
            login(client, "test-admin");

            var page = client.send(request(PAGE, null).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(page.statusCode()).isEqualTo(200);
            assertThat(page.headers().firstValue(HttpHeaders.CONTENT_TYPE)).hasValueSatisfying(value ->
                    assertThat(value).startsWith(MediaType.TEXT_HTML_VALUE));
            assertThat(unversioned(page.body())).contains("사이트 설정 관리", "settings-ui/settings.js",
                    "<link rel=\"stylesheet\" href=\"/admin/common-ui/admin.css\">",
                    "id=\"settingKey\"", "id=\"settingValue\"", "id=\"valueType\"", "id=\"description\"",
                    "name=\"settingValueBoolean\" value=\"true\"", "name=\"settingValueBoolean\" value=\"false\"");
            assertThat(page.body()).containsSubsequence("<aside class=\"sidebar ", "id=\"content\"", "id=\"setting-form\"");

            var script = client.send(request("/admin/settings-ui/settings.js", null).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(script.statusCode()).isEqualTo(200);
            assertThat(script.body()).contains("X-XSRF-TOKEN", "../api/admin/settings");

            var api = request(PATH, null).build();
            assertThat(client.send(api, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(200);

            var put = request(PATH, null).header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .PUT(HttpRequest.BodyPublishers.ofString("""
                            {"settingKey":"site.ui-test","settingValue":"browser","valueType":"STRING"}
                            """));
            assertProblem(client.send(put.build(), HttpResponse.BodyHandlers.ofString()), 403,
                    "요청에 대한 접근이 거부되었습니다.");
            var saved = client.send(put.header("X-XSRF-TOKEN", csrfToken(cookies)).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(saved.statusCode()).isEqualTo(200);

            var refreshed = client.send(api, HttpResponse.BodyHandlers.ofString());
            List<String> keys = JsonPath.read(refreshed.body(), "$[*].settingKey");
            assertThat(keys).contains(key);
        } finally {
            auditRepository.deleteAll(auditLogsFor(key));
            repository.deleteById(key);
        }
    }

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
            var form = Pattern.compile("<form class=\"logout\" method=\"post\" action=\"/logout\">\\s*"
                    + "<input type=\"hidden\" name=\"_csrf\" value=\"([^\"]+)\"").matcher(page.body());
            assertThat(form.find()).isTrue();

            var logout = client.send(htmlRequest("/logout")
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "_csrf=" + URLEncoder.encode(form.group(1), StandardCharsets.UTF_8)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertThat(logout.statusCode()).isEqualTo(302);
            assertThat(logout.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                    assertThat(value).endsWith("/login?logout"));

            var afterLogout = client.send(htmlRequest(PAGE).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(afterLogout.statusCode()).isEqualTo(302);
            assertThat(afterLogout.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                    assertThat(value).endsWith("/login"));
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
            var format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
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
    void auditLogsArePagedTwentyPerPageNewestFirst() {
        var saved = new java.util.ArrayList<AdminAccessLog>();
        for (int i = 0; i < 25; i++) {
            saved.add(auditRepository.save(new AdminAccessLog(null, null, "ACCESS_DENIED", null,
                    "/admin/**", null, null, false, "10.0.1." + i, null, "INSUFFICIENT_PRIVILEGE")));
        }
        try {
            var newestFirst = saved.reversed().stream().map(AdminAccessLog::getId).toList();
            var first = auditService.findPage(1);
            assertThat(first.getSize()).isEqualTo(AdminListSettings.DEFAULT_PAGE_SIZE).isEqualTo(20);
            assertThat(first.getTotalElements()).isEqualTo(auditRepository.count());
            assertThat(first.getContent()).extracting(AdminAccessLogView::id).containsExactlyElementsOf(newestFirst.subList(0, 20));
            assertThat(auditService.findPage(2).getContent()).extracting(AdminAccessLogView::id)
                    .startsWith(newestFirst.subList(20, 25).toArray(Long[]::new));
            assertThat(auditService.findPage(0).getNumber()).isZero();
            assertThat(auditService.findPage(-3).getNumber()).isZero();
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
                assertThat(auditService.findPage(1).getSize()).as("admin.page_size=%s", entry.getKey())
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
            var loginPage = client.send(htmlRequest("/login").build(), HttpResponse.BodyHandlers.ofString());
            var response = submitLogin(client, "/login", loginPage.body(), "test-admin", "test-password");
            assertThat(response.statusCode()).isEqualTo(302);
            var location = URI.create(response.headers().firstValue(HttpHeaders.LOCATION).orElseThrow());
            assertThat(location.getPath()).isEqualTo(DASHBOARD);

            var dashboard = client.send(htmlRequest(location.getPath()).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(dashboard.statusCode()).isEqualTo(200);
            assertThat(dashboard.body()).contains("<title>대시보드 | Javaboard</title>", "님, 환영합니다.");

            // Who signed in and from where, without credentials or request data.
            var audit = auditRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).getFirst();
            assertThat(audit.getAction()).isEqualTo("LOGIN_SUCCESS");
            assertThat(audit.getSuccess()).isTrue();
            assertThat(audit.getHttpMethod()).isEqualTo("POST");
            assertThat(audit.getPath()).isEqualTo("/login");
            assertThat(audit.getUser().getId()).isEqualTo(admin.getUser().getId());
            assertThat(audit.getAdminUser().getId()).isEqualTo(admin.getId());
            assertThat(audit.getIpAddress()).isEqualTo("127.0.0.1");
            assertThat(audit.getUserAgent()).isEqualTo("Javaboard-Integration-Test");
            assertThat(audit.getDetail()).isNull();
            assertThat(audit.getTargetType()).isNull();
            assertThat(audit.getTargetId()).isNull();

            var logs = client.send(htmlRequest("/admin/audit-logs").build(), HttpResponse.BodyHandlers.ofString());
            assertThat(logs.body()).containsSubsequence(">test-admin<", ">LOGIN_SUCCESS</span>", ">/login</div>");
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
            assertThat(items.get(0)).contains(">LOGIN_SUCCESS</span>", ">성공</span>", ">test-admin</span>");
            assertThat(items.get(1)).contains(">LOGIN_FAILURE</span>", ">실패</span>", ">BAD_CREDENTIALS</span>");
            assertThat(items.get(2)).contains(">SITE_SETTING_UPDATE</span>", ">성공</span>", ">test-admin</span>");
            assertThat(html).contains("href=\"/admin/settings\"", "href=\"/admin/audit-logs\"")
                    .doesNotContain("username=test-admin");
        } finally {
            auditRepository.deleteAll(List.of(success, failure, old));
        }
    }

    private static long statValue(String html, String cardId) {
        var matcher = Pattern.compile("id=\"" + cardId + "\".*?class=\"stat-value[^\"]*\">(\\d+)<", Pattern.DOTALL)
                .matcher(html);
        assertThat(matcher.find()).as("stat card %s", cardId).isTrue();
        return Long.parseLong(matcher.group(1));
    }

    @Test
    void dashboardRequiresAnActiveAdministrator() throws Exception {
        var anonymous = send(htmlRequest(DASHBOARD));
        assertThat(anonymous.statusCode()).isEqualTo(302);
        assertThat(anonymous.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(value).endsWith("/login"));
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
                assertThat(value).endsWith("/login"));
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

    private void login(HttpClient client, String username) throws Exception {
        var loginPage = client.send(htmlRequest("/login").build(), HttpResponse.BodyHandlers.ofString());
        assertThat(loginPage.statusCode()).isEqualTo(200);
        var response = submitLogin(client, "/login", loginPage.body(), username, "test-password");
        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(URI.create(value).getPath()).isEqualTo(DASHBOARD));
    }

    private HttpRequest.Builder htmlRequest(String path) {
        return request(path, null).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE);
    }

    private HttpResponse<String> submitLogin(HttpClient client, String path, String html, String username, String password)
            throws Exception {
        var csrf = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
        assertThat(csrf.find()).isTrue();
        var login = htmlRequest(path)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString("username=" + username + "&password=" + password
                        + "&_csrf=" + URLEncoder.encode(csrf.group(1), StandardCharsets.UTF_8)))
                .build();
        return client.send(login, HttpResponse.BodyHandlers.ofString());
    }

    private String csrfToken(CookieManager cookies) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> "XSRF-TOKEN".equals(cookie.getName()))
                .findFirst().orElseThrow().getValue();
    }

    @Test
    void nonActiveUserCannotAuthenticateEvenWithAnActiveAdminRecord() throws Exception {
        assertProblem(get(PATH, "test-disabled-user"), 401, "인증이 필요합니다.");
        assertSecurityAudit("LOGIN_FAILURE", PATH, "ACCOUNT_DISABLED");
    }

    @Test
    void wrongPasswordForKnownDatabaseAdminIsRejected() throws Exception {
        String token = Base64.getEncoder().encodeToString("test-admin:wrong-password".getBytes(StandardCharsets.UTF_8));
        var request = request(PATH, null).header(HttpHeaders.AUTHORIZATION, "Basic " + token);
        assertProblem(send(request), 401, "인증이 필요합니다.");
        assertSecurityAudit("LOGIN_FAILURE", PATH, "BAD_CREDENTIALS");
    }

    @Test
    void failedFormLoginPreservesRedirectAndAuditsOnlySafeMetadata() throws Exception {
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
            var loginPage = client.send(htmlRequest("/login").build(), HttpResponse.BodyHandlers.ofString());
            assertThat(loginPage.statusCode()).isEqualTo(200);
            String message = "아이디 또는 비밀번호가 올바르지 않습니다.";
            assertThat(loginPage.body()).doesNotContain(message);
            var response = submitLogin(client, "/login?secret=private", loginPage.body(), "test-admin", "wrong-secret");
            assertThat(response.statusCode()).isEqualTo(302);
            var location = URI.create(response.headers().firstValue(HttpHeaders.LOCATION).orElseThrow());
            assertThat(location.getPath()).isEqualTo("/login");
            assertThat(location.getQuery()).isEqualTo("error=true");
            var errorPage = client.send(htmlRequest(location.getPath() + "?" + location.getQuery()).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(errorPage.statusCode()).isEqualTo(200);
            assertThat(errorPage.body()).containsSubsequence("class=\"login-error\" role=\"alert\"", message, "<form");
            assertSecurityAudit("LOGIN_FAILURE", "/login", "BAD_CREDENTIALS");
        }
    }

    @Test
    void deniedApiAndUiRequestsAreAudited() throws Exception {
        assertProblem(get(PATH, null), 401, "인증이 필요합니다.");
        assertSecurityAudit("ACCESS_DENIED", PATH, "AUTHENTICATION_REQUIRED");

        assertProblem(get(PATH, "test-member"), 403, "요청에 대한 접근이 거부되었습니다.");
        assertSecurityAudit("ACCESS_DENIED", PATH, "INSUFFICIENT_PRIVILEGE");

        assertProblem(put("test-admin", PUT_BODY, false), 403, "요청에 대한 접근이 거부되었습니다.");
        assertSecurityAudit("ACCESS_DENIED", PATH, "CSRF_REJECTED");

        assertThat(send(request(PAGE, null).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE)).statusCode())
                .isEqualTo(302);
        assertSecurityAudit("ACCESS_DENIED", PAGE, "AUTHENTICATION_REQUIRED");

        assertThat(get(PAGE, null).statusCode()).isEqualTo(401);
        assertSecurityAudit("ACCESS_DENIED", PAGE, "AUTHENTICATION_REQUIRED");

        assertThat(get(PAGE, "test-member").statusCode()).isEqualTo(403);
        assertSecurityAudit("ACCESS_DENIED", PAGE, "INSUFFICIENT_PRIVILEGE");
    }

    @Test
    void failureAuditCommitsEvenWhenTheCallingTransactionRollsBack() {
        String key = "site.security-audit-rollback";
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            repository.save(new SiteSetting(key, "rollback", "STRING", null));
            auditService.recordSecurityFailure("ACCESS_DENIED", PATH, "INSUFFICIENT_PRIVILEGE",
                    "127.0.0.1", "Javaboard-Integration-Test");
            throw new IllegalStateException("rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(repository.existsById(key)).isFalse();
        assertSecurityAudit("ACCESS_DENIED", PATH, "INSUFFICIENT_PRIVILEGE");
    }

    private void assertSecurityAudit(String action, String path, String reason) {
        var audit = auditRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).getFirst();
        assertThat(audit.getAction()).isEqualTo(action);
        assertThat(audit.getPath()).isEqualTo(path);
        assertThat(audit.getDetail()).isEqualTo(reason);
        assertThat(audit.getSuccess()).isFalse();
        assertThat(audit.getIpAddress()).isEqualTo("127.0.0.1");
        assertThat(audit.getUserAgent()).isEqualTo("Javaboard-Integration-Test");
        assertThat(audit.getUser()).isNull();
        assertThat(audit.getAdminUser()).isNull();
        assertThat(audit.getTargetId()).isNull();
    }

    @Test
    void controllerMethodsRequireAdminIndependentlyOfUrlSecurity() {
        var member = org.springframework.security.core.userdetails.User.withUsername("test-member")
                .password("unused").roles("USER").build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(member, null, member.getAuthorities()));
        SecurityContextHolder.setContext(context);
        try {
            assertThatThrownBy(controller::findAll).isInstanceOf(AccessDeniedException.class);
            var request = new SiteSettingUpdateRequest("site.put-test", "", "STRING", null);
            assertThatThrownBy(() -> controller.updateSetting(request)).isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        var response = send(request(PATH, null).setHeader("Accept", MediaType.TEXT_HTML_VALUE));
        var problem = assertProblem(response, 401, "인증이 필요합니다.");
        assertThat(problem.read("$.title", String.class)).isEqualTo("Unauthorized");
        assertThat(response.headers().firstValue(HttpHeaders.WWW_AUTHENTICATE)).contains("Basic realm=\"Realm\"");
    }

    @Test
    void invalidBasicCredentialsReturnUnauthorizedProblem() throws Exception {
        var response = get(PATH, "unknown-user");

        assertProblem(response, 401, "인증이 필요합니다.");
        assertThat(response.headers().firstValue(HttpHeaders.WWW_AUTHENTICATE)).contains("Basic realm=\"Realm\"");
        assertThat(response.body()).doesNotContain("unknown-user");
        assertSecurityAudit("LOGIN_FAILURE", PATH, "BAD_CREDENTIALS");
    }

    @Test
    void nonApiPathStillRedirectsToFormLogin() throws Exception {
        var response = send(request("/", null).setHeader("Accept", MediaType.TEXT_HTML_VALUE));

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(response.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(value).endsWith("/login"));
    }

    @Test
    void adminCanCreateAndUpdateASetting() throws Exception {
        String key = "site.put-test";
        try {
            var created = put("test-admin", PUT_BODY, true);
            assertThat(created.statusCode()).isEqualTo(200);
            var createdJson = JsonPath.parse(created.body());
            assertThat(createdJson.read("$.settingKey", String.class)).isEqualTo(key);
            assertThat(createdJson.read("$.settingValue", String.class)).isEmpty();
            var saved = repository.findById(key).orElseThrow();
            assertThat(saved.getDescription()).isEqualTo("New setting");
            assertThat(saved.getUpdatedAt()).isNotNull();

            var updated = put("test-admin", """
                    {"settingKey":" site.put-test ","settingValue":"true","valueType":"BOOLEAN"}
                    """, true);
            assertThat(updated.statusCode()).isEqualTo(200);
            var updatedJson = JsonPath.parse(updated.body());
            assertThat(updatedJson.read("$.settingKey", String.class)).isEqualTo(key);
            assertThat(updatedJson.read("$.settingValue", String.class)).isEqualTo("true");
            assertThat(updatedJson.read("$.valueType", String.class)).isEqualTo("BOOLEAN");
            assertThat(updatedJson.read("$.description", String.class)).isEqualTo("New setting");
            assertThat(Instant.parse(updatedJson.read("$.updatedAt", String.class))).isNotNull();
            var persisted = repository.findById(key).orElseThrow();
            assertThat(persisted.getSettingValue()).isEqualTo("true");
            assertThat(persisted.getValueType()).isEqualTo("BOOLEAN");
            assertThat(persisted.getDescription()).isEqualTo("New setting");
            assertThat(repository.existsById(" " + key + " ")).isFalse();

            var explicitNull = put("test-admin", """
                    {"settingKey":"site.put-test","settingValue":"false","valueType":"BOOLEAN","description":null}
                    """, true);
            assertThat(explicitNull.statusCode()).isEqualTo(200);
            assertThat(repository.findById(key).orElseThrow().getDescription()).isEqualTo("New setting");
        } finally {
            repository.deleteById(key);
        }
    }

    @Test
    void adminCannotPutWithBlankKeyOrMissingValue() throws Exception {
        assertThat(put("test-admin", """
                {"settingKey":" ","settingValue":"value","valueType":"STRING"}
                """, true).statusCode()).isEqualTo(400);
        assertThat(put("test-admin", """
                {"settingKey":"site.invalid","valueType":"STRING"}
                """, true).statusCode()).isEqualTo(400);
        assertThat(repository.existsById("site.invalid")).isFalse();
    }

    @Test
    void adminCannotPutKeyWithInternalWhitespace() throws Exception {
        assertThat(put("test-admin", """
                {"settingKey":"site.invalid key","settingValue":"value","valueType":"STRING"}
                """, true).statusCode()).isEqualTo(400);
        assertThat(repository.existsById("site.invalid key")).isFalse();
    }

    @Test
    void mixedCaseKeyUpdatesTheExistingLowercaseRow() throws Exception {
        String key = "site.case-normalization";
        String mixedCaseKey = "SITE.Case-Normalization";
        try {
            repository.saveAndFlush(new SiteSetting(key, "before", "STRING", null));

            var response = put("test-admin", """
                    {"settingKey":"  SITE.Case-Normalization  ","settingValue":"after","valueType":"STRING"}
                    """, true);

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(JsonPath.parse(response.body()).read("$.settingKey", String.class)).isEqualTo(key);
            assertThat(repository.findById(key).orElseThrow().getSettingValue()).isEqualTo("after");
            assertThat(repository.existsById(mixedCaseKey)).isFalse();
        } finally {
            repository.deleteAllById(List.of(key, mixedCaseKey));
        }
    }

    @Test
    void adminCannotPutKeysStartingWithPunctuation() throws Exception {
        for (String key : List.of(".site", "_site", "-site", "...")) {
            var response = put("test-admin", """
                    {"settingKey":"%s","settingValue":"value","valueType":"STRING"}
                    """.formatted(key), true);

            var problem = assertProblem(response, 400, "요청 필드 검증에 실패했습니다.");
            List<String> errors = problem.read("$.errors.settingKey");
            assertThat(errors).isNotEmpty();
        }
    }

    @Test
    void adminCannotPutWithUnsupportedValueType() throws Exception {
        assertThat(put("test-admin", """
                {"settingKey":"site.invalid-type","settingValue":"value","valueType":"UNKNOWN"}
                """, true).statusCode()).isEqualTo(400);
        assertThat(repository.existsById("site.invalid-type")).isFalse();
    }

    @Test
    void settingValueEnforcesTheLengthLimit() throws Exception {
        String key = "site.length-test";
        String value = "x".repeat(10_000);
        String body = """
                {"settingKey":"%s","settingValue":"%s","valueType":"STRING"}
                """;
        try {
            assertThat(put("test-admin", body.formatted(key, value), true).statusCode()).isEqualTo(200);

            var response = put("test-admin", body.formatted(key, value + "x"), true);
            var problem = assertProblem(response, 400, "요청 필드 검증에 실패했습니다.");
            List<String> errors = problem.read("$.errors.settingValue");
            assertThat(errors).isNotEmpty();
            assertThat(repository.findById(key).orElseThrow().getSettingValue()).isEqualTo(value);
        } finally {
            repository.deleteById(key);
        }
    }

    @Test
    void successfulPutsAuditTheAuthenticatedActorAndRequestMetadata() throws Exception {
        String key = "site.audit-test";
        String body = """
                {"settingKey":" SITE.Audit-Test ","settingValue":"%s","valueType":"STRING"}
                """;
        try {
            assertThat(put("test-admin", body.formatted("first-setting-value"), true).statusCode()).isEqualTo(200);
            assertThat(put("test-admin", body.formatted("second-setting-value"), true).statusCode()).isEqualTo(200);

            var logs = auditLogsFor(key);
            assertThat(logs).hasSize(2).allSatisfy(log -> {
                assertThat(log.getAction()).isEqualTo("SITE_SETTING_UPDATE");
                assertThat(log.getHttpMethod()).isEqualTo("PUT");
                assertThat(log.getPath()).isEqualTo(PATH);
                assertThat(log.getTargetType()).isEqualTo("SITE_SETTING");
                assertThat(log.getTargetId()).isEqualTo(key);
                assertThat(log.getSuccess()).isTrue();
                assertThat(log.getIpAddress()).isNotBlank();
                var address = InetAddress.getByName(log.getIpAddress());
                assertThat(address.isLoopbackAddress()).isTrue();
                assertThat(address).as("audit IP is recorded as IPv4").isInstanceOf(java.net.Inet4Address.class);
                assertThat(log.getIpAddress()).isEqualTo("127.0.0.1");
                assertThat(log.getUserAgent()).isEqualTo("Javaboard-Integration-Test");
                assertThat(log.getDetail()).isEqualTo("username=test-admin");
                assertThat(log.getUser().getId()).isEqualTo(admin.getUser().getId());
                assertThat(log.getAdminUser().getId()).isEqualTo(admin.getId());
                assertThat(log.getCreatedAt()).isNotNull();
            });
        } finally {
            auditRepository.deleteAll(auditLogsFor(key));
            repository.deleteById(key);
        }
    }

    @Test
    void auditFailureRollsBackTheSettingUpdate() throws Exception {
        String key = "site.audit-rollback";
        repository.save(new SiteSetting(key, "before", "STRING", null));
        try {
            doThrow(new IllegalStateException("audit storage failed")).when(auditRepository)
                    .save(argThat(log -> log != null && key.equals(log.getTargetId())));

            var response = put("test-admin", """
                    {"settingKey":"site.audit-rollback","settingValue":"after","valueType":"STRING"}
                    """, true);

            assertProblem(response, 500, "서버 내부 오류가 발생했습니다.");
            assertThat(repository.findById(key).orElseThrow().getSettingValue()).isEqualTo("before");
            assertThat(auditLogsFor(key)).isEmpty();
        } finally {
            auditRepository.deleteAll(auditLogsFor(key));
            repository.deleteById(key);
        }
    }

    private List<AdminAccessLog> auditLogsFor(String key) {
        return auditRepository.findAll().stream()
                .filter(log -> key.equals(log.getTargetId()))
                .toList();
    }

    @Test
    void stripsDescriptionAndTreatsBlankAsAbsent() throws Exception {
        String key = "site.description-normalization";
        String body = """
                {"settingKey":"%s","settingValue":"value","valueType":"STRING","description":"%s"}
                """;
        try {
            assertThat(put("test-admin", body.formatted(key, "  "), true).statusCode()).isEqualTo(200);
            assertThat(repository.findById(key).orElseThrow().getDescription()).isNull();

            assertThat(put("test-admin", body.formatted(key, "  description  "), true).statusCode()).isEqualTo(200);
            assertThat(repository.findById(key).orElseThrow().getDescription()).isEqualTo("description");

            assertThat(put("test-admin", body.formatted(key, ""), true).statusCode()).isEqualTo(200);
            assertThat(repository.findById(key).orElseThrow().getDescription()).isEqualTo("description");
        } finally {
            repository.deleteById(key);
        }
    }

    @Test
    void validationFailureReturnsMessagesByField() throws Exception {
        var response = put("test-admin", """
                {"settingKey":"invalid key","valueType":"UNKNOWN"}
                """, true);

        var problem = assertProblem(response, 400, "요청 필드 검증에 실패했습니다.");
        Map<String, List<String>> errors = problem.read("$.errors");
        assertThat(errors).containsOnlyKeys("settingKey", "settingValue", "valueType");
        assertThat(errors.get("settingKey")).isNotEmpty().allSatisfy(message -> assertThat(message).isNotBlank());
        assertThat(errors.get("settingValue")).isNotEmpty().allSatisfy(message -> assertThat(message).isNotBlank());
        assertThat(errors.get("valueType")).containsExactly("지원하지 않는 설정 값 유형입니다.");
    }

    @Test
    void malformedJsonReturnsBadRequestProblem() throws Exception {
        var response = put("test-admin", "{\"settingKey\":", true);

        assertProblem(response, 400, "잘못된 요청 본문 형식입니다.");
    }

    @Test
    void unsupportedContentTypeReturnsProblemAndSupportedType() throws Exception {
        var response = put("test-admin", PUT_BODY, true, MediaType.TEXT_PLAIN_VALUE);

        assertProblem(response, 415, "지원하지 않는 Content-Type입니다.");
        assertThat(response.headers().firstValue("Accept")).contains(MediaType.APPLICATION_JSON_VALUE);
    }

    @Test
    void integrityViolationReturnsConflictWithoutInternalDetails() throws Exception {
        var request = new SiteSettingUpdateRequest("site.conflict-test", "value", "STRING", null);
        doThrow(new DataIntegrityViolationException("internal constraint name"))
                .when(service).updateSetting(request);

        var response = put("test-admin", """
                {"settingKey":"site.conflict-test","settingValue":"value","valueType":"STRING"}
                """, true);

        assertProblem(response, 409, "데이터 무결성 제약조건 위반 또는 동시성 충돌이 발생했습니다.");
        assertThat(response.body()).doesNotContain("internal constraint name");
    }

    @Test
    void unexpectedExceptionReturnsInternalServerErrorWithoutInternalDetails() throws Exception {
        doThrow(new IllegalStateException("internal failure detail")).when(service).findAll();

        var response = get(PATH, "test-admin");

        assertProblem(response, 500, "서버 내부 오류가 발생했습니다.");
        assertThat(response.body()).doesNotContain("internal failure detail", "IllegalStateException");
    }

    @Test
    void securityExceptionFromMvcStillUsesSpringSecurity() throws Exception {
        doThrow(new AccessDeniedException("denied")).when(service).findAll();

        assertProblem(get(PATH, "test-admin"), 403, "요청에 대한 접근이 거부되었습니다.");
    }

    @Test
    void unmappedPathReturnsNotFoundProblem() throws Exception {
        String path = "/api/admin/not-mapped";
        assertProblemAt(get(path, "test-admin"), 404, path);
    }

    @Test
    void unsupportedMethodReturnsProblemAndAllowedMethods() throws Exception {
        var post = request(PATH, "test-admin").POST(HttpRequest.BodyPublishers.noBody());
        addCsrf(post, "test-admin");
        var response = send(post);

        assertProblemAt(response, 405, PATH);
        assertThat(response.headers().firstValue("Allow")).hasValueSatisfying(value ->
                assertThat(value).contains("GET", "PUT"));
    }

    @Test
    void unsupportedAcceptTypeReturnsNotAcceptableProblem() throws Exception {
        var request = request(PATH, "test-admin").setHeader("Accept", MediaType.APPLICATION_XML_VALUE);

        assertProblemAt(send(request), 406, PATH);
    }

    @Test
    void regularUserCannotPutEvenWithCsrfToken() throws Exception {
        assertProblem(put("test-member", PUT_BODY, true), 403, "요청에 대한 접근이 거부되었습니다.");
        assertThat(repository.existsById("site.put-test")).isFalse();
    }

    @Test
    void unauthenticatedPutWithCsrfTokenIsRejected() throws Exception {
        assertProblem(put(null, PUT_BODY, true), 401, "인증이 필요합니다.");
    }

    @Test
    void adminCannotPutWithoutCsrfToken() throws Exception {
        assertProblem(put("test-admin", PUT_BODY, false), 403, "요청에 대한 접근이 거부되었습니다.");
    }

    @Test
    void openApiDocumentsTheResponseAndAuthentication() throws Exception {
        var response = get("/v3/api-docs", null);

        assertThat(response.statusCode()).isEqualTo(200);
        var json = JsonPath.parse(response.body());
        String operation = "$.paths['" + PATH + "'].get";
        assertThat(json.read(operation + ".tags[0]", String.class)).isEqualTo("Admin - Site Settings");
        assertThat(json.read(operation + ".responses['200'].content['application/json'].schema.items['$ref']", String.class))
                .isEqualTo("#/components/schemas/SiteSettingResponse");
        List<String> basicAuthScopes = json.read(operation + ".security[0].basicAuth");
        assertThat(basicAuthScopes).isEmpty();
        assertThat(json.read("$.components.securitySchemes.basicAuth.scheme", String.class)).isEqualTo("basic");

        String updateOperation = "$.paths['" + PATH + "'].put";
        assertThat(json.read(updateOperation + ".requestBody.content['application/json'].schema['$ref']", String.class))
                .isEqualTo("#/components/schemas/SiteSettingUpdateRequest");
        Map<String, Object> responses = json.read(updateOperation + ".responses");
        assertThat(responses).containsKeys("200", "400", "401", "403", "409", "415");
    }

    private DocumentContext assertProblem(HttpResponse<String> response, int status, String detail) {
        var problem = assertProblemAt(response, status, PATH);
        assertThat(problem.read("$.detail", String.class)).isEqualTo(detail);
        return problem;
    }

    private DocumentContext assertProblemAt(HttpResponse<String> response, int status, String path) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(value ->
                assertThat(value).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE));
        var problem = JsonPath.parse(response.body());
        assertThat(problem.read("$.status", Integer.class)).isEqualTo(status);
        assertThat(problem.read("$.detail", String.class)).isNotBlank();
        assertThat(problem.read("$.instance", String.class)).isEqualTo(path);
        return problem;
    }

    private HttpResponse<String> get(String path, String username) throws IOException, InterruptedException {
        return send(request(path, username));
    }

    private HttpResponse<String> put(String username, String body, boolean withCsrf) throws IOException, InterruptedException {
        return put(username, body, withCsrf, MediaType.APPLICATION_JSON_VALUE);
    }

    private HttpResponse<String> put(String username, String body, boolean withCsrf, String contentType)
            throws IOException, InterruptedException {
        var request = request(PATH, username)
                .header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofString(body));
        if (withCsrf) {
            addCsrf(request, username);
        }
        return send(request);
    }

    private void addCsrf(HttpRequest.Builder request, String username) throws IOException, InterruptedException {
        var cookie = get("/v3/api-docs", username).headers().allValues("Set-Cookie").stream()
                .flatMap(value -> HttpCookie.parse(value).stream())
                .filter(candidate -> candidate.getName().equals("XSRF-TOKEN"))
                .findFirst().orElseThrow();
        request.header("Cookie", "XSRF-TOKEN=" + cookie.getValue())
                .header("X-XSRF-TOKEN", cookie.getValue());
    }

    private HttpRequest.Builder request(String path, String username) {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "application/json")
                .header(HttpHeaders.USER_AGENT, "Javaboard-Integration-Test")
                .timeout(Duration.ofSeconds(10));
        if (username != null) {
            var token = Base64.getEncoder().encodeToString((username + ":test-password").getBytes(StandardCharsets.UTF_8));
            request.header("Authorization", "Basic " + token);
        }
        return request;
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

}
