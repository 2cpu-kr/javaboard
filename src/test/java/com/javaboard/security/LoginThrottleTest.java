package com.javaboard.security;

import com.javaboard.domain.security.AdminRole;
import com.javaboard.config.SecurityConfig;
import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.audit.SecurityAuditLogRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.service.member.AccountLockService;
import com.javaboard.support.WebIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Pattern;

import static com.javaboard.support.TestHtml.unversioned;
import static org.assertj.core.api.Assertions.assertThat;

/** Sign-in attempt limits and the security headers, in a context with low limits of its own. */
@TestPropertySource(properties = {
        "javaboard.security.login.max-failures-per-username=3",
        // Above the most failures any other test here makes from 127.0.0.1 (the limiter is cleared after each test).
        "javaboard.security.login.max-failures-per-ip=6"
})
class LoginThrottleTest extends WebIntegrationTest {

    private static final String PASSWORD = "S3cure!pass";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private SecurityAuditLogRepository auditRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LoginAttemptLimiter limiter;

    @Autowired
    private AccountLockService accountLockService;

    @AfterEach
    void reset() {
        limiter.clear();
        jdbcTemplate.update("DELETE FROM security_audit_logs");  // every row, failures included
    }

    @Test
    void repeatedFailuresLockTheAccountForFormLoginAndBasicAuth() throws Exception {
        saveAdmin("throttle-admin");
        try (var browser = browser()) {
            for (int i = 0; i < 3; i++) {
                assertThat(adminLoginRedirect(browser, "throttle-admin", "Wrong!pass1")).isEqualTo("/admin/login?error=true");
            }
            // Even the right password is refused while locked, with its own message.
            assertThat(adminLoginRedirect(browser, "throttle-admin", PASSWORD)).isEqualTo("/admin/login?error=locked");
            assertThat(get(browser, "/admin/login?error=locked").body())
                    .contains("로그인 실패가 너무 많아 잠시 로그인할 수 없습니다.")
                    .doesNotContain("아이디 또는 비밀번호가 올바르지 않습니다.");

            // Locked in the database, so the lock holds across restarts; the count starts again.
            var user = userRepository.findByUsername("throttle-admin").orElseThrow();
            assertThat(user.getFailedLoginCount()).isZero();
            assertThat(user.getLockedUntil()).isAfter(Instant.now());
            assertThat(accountLockService.isLocked("throttle-admin", Instant.now())).isTrue();

            var audit = auditRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).getFirst();
            assertThat(audit.getAction()).isEqualTo("LOGIN_FAILURE");
            assertThat(audit.getDetail()).isEqualTo("ACCOUNT_LOCKED");
        }

        var basic = HttpClient.newHttpClient().send(request("/api/admin/settings")
                .header(HttpHeaders.AUTHORIZATION, "Basic " + Base64.getEncoder()
                        .encodeToString(("throttle-admin:" + PASSWORD).getBytes(StandardCharsets.UTF_8)))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(basic.statusCode()).isEqualTo(401);
    }

    @Test
    void theRightPasswordOnTheOtherKindsPageCountsAsAFailure() throws Exception {
        saveAdmin("kind-admin");
        try (var browser = browser()) {
            // An administrator's right password on the members' page is refused like a wrong one and counted, so
            // the lock does not reveal that it was right.
            for (int i = 0; i < 3; i++) {
                assertThat(loginRedirect(browser, "kind-admin", PASSWORD)).isEqualTo("/login?error=true");
            }
            assertThat(adminLoginRedirect(browser, "kind-admin", PASSWORD)).isEqualTo("/admin/login?error=locked");
        }
    }

    @Test
    void manyFailuresFromOneAddressRefuseEveryAccountFromIt() throws Exception {
        saveAdmin("ip-target");
        try (var browser = browser()) {
            // One failure per username, so no account reaches its own limit; the address does.
            for (int i = 0; i < 6; i++) {
                assertThat(adminLoginRedirect(browser, "ip-guess-" + i, "Wrong!pass1")).isEqualTo("/admin/login?error=true");
            }
            assertThat(adminLoginRedirect(browser, "ip-target", PASSWORD)).isEqualTo("/admin/login?error=locked");
        }
        assertThat(basic("ip-target", PASSWORD).statusCode()).isEqualTo(401);
        // The account itself is not locked: the refusal came from the address.
        assertThat(userRepository.findByUsername("ip-target").orElseThrow().getLockedUntil()).isNull();

        limiter.clear();
        assertThat(basic("ip-target", PASSWORD).statusCode()).isEqualTo(200);
    }

    @Test
    void accountsWithoutALockAreNotLocked() {
        // locked_until is null for an account that was never locked, and there is no row for an unknown name.
        saveAdmin("throttle-never-locked");
        assertThat(accountLockService.isLocked("throttle-never-locked", Instant.now())).isFalse();
        assertThat(accountLockService.isLocked("throttle-no-such-user", Instant.now())).isFalse();

        jdbcTemplate.update("update users set locked_until = ? where username = 'throttle-never-locked'",
                java.sql.Timestamp.from(Instant.now().minusSeconds(60)));
        assertThat(accountLockService.isLocked("throttle-never-locked", Instant.now())).isFalse();
    }

    @Test
    void afterTheLockEndsTheRightPasswordSignsInAndClearsTheLock() throws Exception {
        saveAdmin("throttle-expired");
        try (var browser = browser()) {
            for (int i = 0; i < 3; i++) {
                adminLoginRedirect(browser, "throttle-expired", "Wrong!pass1");
            }
            assertThat(adminLoginRedirect(browser, "throttle-expired", PASSWORD)).isEqualTo("/admin/login?error=locked");

            // Fifteen minutes later (moved back in the database rather than waited for).
            jdbcTemplate.update("update users set locked_until = ? where username = 'throttle-expired'",
                    java.sql.Timestamp.from(Instant.now().minusSeconds(1)));
            assertThat(adminLoginRedirect(browser, "throttle-expired", PASSWORD)).isEqualTo("/admin/dashboard");
        }
        var user = userRepository.findByUsername("throttle-expired").orElseThrow();
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.getFailedLoginCount()).isZero();
    }

    @Test
    void aSuccessfulSignInClearsTheFailureCount() throws Exception {
        saveAdmin("throttle-recover");
        try (var browser = browser()) {
            adminLoginRedirect(browser, "throttle-recover", "Wrong!pass1");
            adminLoginRedirect(browser, "throttle-recover", "Wrong!pass1");
            assertThat(jdbcTemplate.queryForObject(
                    "select failed_login_count from users where username = 'throttle-recover'", Integer.class)).isEqualTo(2);
            assertThat(adminLoginRedirect(browser, "throttle-recover", PASSWORD)).isEqualTo("/admin/dashboard");
            assertThat(jdbcTemplate.queryForObject(
                    "select failed_login_count from users where username = 'throttle-recover'", Integer.class)).isZero();
        }
    }

    @Test
    void aLockedAccountDoesNotBlockOtherAccounts() throws Exception {
        saveAdmin("throttle-target");
        saveAdmin("throttle-other");
        try (var browser = browser()) {
            for (int i = 0; i < 3; i++) {
                adminLoginRedirect(browser, "throttle-target", "Wrong!pass1");
            }
            assertThat(adminLoginRedirect(browser, "throttle-other", PASSWORD)).isEqualTo("/admin/dashboard");
        }
    }

    @Test
    void pagesAllowOnlyTheirOwnScriptsAndStyles() throws Exception {
        saveAdmin("headers-admin");
        try (var browser = browser()) {
            var login = get(browser, "/login");
            assertThat(login.headers().firstValue("Content-Security-Policy")).hasValue(SecurityConfig.CONTENT_SECURITY_POLICY);
            assertThat(unversioned(login.body())).contains("<link rel=\"stylesheet\" href=\"/site-ui/site.css\">").doesNotContain("<style");
            var css = get(browser, "/site-ui/site.css");
            assertThat(css.statusCode()).isEqualTo(200);
            assertThat(css.headers().firstValue(HttpHeaders.CONTENT_TYPE)).hasValueSatisfying(type -> assertThat(type).startsWith("text/css"));

            assertThat(adminLoginRedirect(browser, "headers-admin", PASSWORD)).isEqualTo("/admin/dashboard");
            var dashboard = get(browser, "/admin/dashboard");
            assertThat(dashboard.statusCode()).isEqualTo(200);
            assertThat(dashboard.headers().firstValue("Content-Security-Policy")).hasValue(SecurityConfig.CONTENT_SECURITY_POLICY);
            assertThat(unversioned(dashboard.body())).contains("href=\"/admin/common-ui/admin.css\"")
                    .doesNotContain("cdn.tailwindcss.com").doesNotContain("<style");
            var adminCss = get(browser, "/admin/common-ui/admin.css");
            assertThat(adminCss.statusCode()).isEqualTo(200);
            assertThat(adminCss.body()).contains("#admin-notice[hidden]{display:none!important}");
        }

        var docs = send(request("/v3/api-docs").GET());
        assertThat(docs.statusCode()).isEqualTo(200);
        assertThat(docs.headers().firstValue("Content-Security-Policy")).isEmpty();
    }

    @Test
    void staticFilesAreCachedUnderContentHashedNamesAndCompressed() throws Exception {
        saveAdmin("cache-admin");
        try (var browser = browser()) {
            var login = get(browser, "/login");
            assertThat(login.headers().firstValue(HttpHeaders.CACHE_CONTROL)).hasValueSatisfying(value -> assertThat(value).contains("no-store"));
            var loginCss = Pattern.compile("href=\"(/site-ui/site-[0-9a-f]{32}\\.css)\"").matcher(login.body());
            assertThat(loginCss.find()).isTrue();
            assertLongCached(get(browser, loginCss.group(1)));

            assertThat(adminLoginRedirect(browser, "cache-admin", PASSWORD)).isEqualTo("/admin/dashboard");
            var dashboard = get(browser, "/admin/dashboard");
            assertThat(dashboard.headers().firstValue(HttpHeaders.CACHE_CONTROL)).hasValueSatisfying(value -> assertThat(value).contains("no-store"));
            var adminCss = Pattern.compile("href=\"(/admin/common-ui/admin-[0-9a-f]{32}\\.css)\"").matcher(dashboard.body());
            assertThat(adminCss.find()).isTrue();
            var css = browser.send(htmlRequest(adminCss.group(1)).header(HttpHeaders.ACCEPT_ENCODING, "gzip").GET().build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            assertLongCached(css);
            assertThat(css.headers().firstValue(HttpHeaders.CONTENT_ENCODING)).hasValue("gzip");
        }
    }

    @Test
    void anySignedInUserLoadsAdminAssetsWithoutTheAdministratorCheck() throws Exception {
        userRepository.save(new User("asset-member", passwordEncoder.encode(PASSWORD)));
        try (var browser = browser()) {
            loginMember(browser, "asset-member", PASSWORD);
            assertThat(get(browser, "/admin/dashboard").statusCode()).isEqualTo(403);
            assertThat(get(browser, "/admin/common-ui/notice.js").statusCode()).isEqualTo(200);
        }
        // Signed out, assets are not served.
        assertThat(get(browser(), "/admin/common-ui/notice.js").statusCode()).isEqualTo(302);
    }

    @Test
    void basicAuthSignInsAreRememberedUntilThePasswordChanges() throws Exception {
        saveAdmin("basic-admin");
        for (int i = 0; i < 2; i++) {
            assertThat(basic("basic-admin", PASSWORD).statusCode()).isEqualTo(200);
        }
        jdbcTemplate.update("update users set password_hash = ? where username = 'basic-admin'", passwordEncoder.encode("N3w!password"));
        assertThat(basic("basic-admin", PASSWORD).statusCode()).isEqualTo(401);
        assertThat(basic("basic-admin", "N3w!password").statusCode()).isEqualTo(200);

        jdbcTemplate.update("update users set status = 'BLOCKED' where username = 'basic-admin'");
        assertThat(basic("basic-admin", "N3w!password").statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> basic(String username, String password) throws Exception {
        return HttpClient.newHttpClient().send(request("/api/admin/settings")
                .header(HttpHeaders.AUTHORIZATION, "Basic " + Base64.getEncoder()
                        .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8)))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertLongCached(HttpResponse<?> response) {
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue(HttpHeaders.CACHE_CONTROL)).hasValueSatisfying(value ->
                assertThat(value).contains("max-age=31536000", "private").doesNotContain("no-store"));
    }

    private void saveAdmin(String username) {
        grantAllAdminMenus(adminUserRepository.save(new AdminUser(userRepository.save(new User(username, passwordEncoder.encode(PASSWORD))), AdminRole.ADMIN)));
    }

}
