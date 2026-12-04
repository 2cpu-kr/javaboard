package com.javaboard.security;

import com.javaboard.config.SecurityConfig;
import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Sign-in attempt limits and the security headers, in a context with low limits of its own. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:login-throttle-test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "javaboard.security.login.max-failures-per-username=3",
        "javaboard.security.login.max-failures-per-ip=1000"
})
class LoginThrottleTest {

    private static final String PASSWORD = "S3cure!pass";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private AdminAccessLogRepository auditRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LoginAttemptLimiter limiter;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void reset() {
        limiter.clear();
        jdbcTemplate.update("DELETE FROM admin_access_logs");
    }

    @Test
    void repeatedFailuresLockTheAccountForFormLoginAndBasicAuth() throws Exception {
        saveAdmin("throttle-admin");
        try (var browser = client()) {
            for (int i = 0; i < 3; i++) {
                assertThat(submitLogin(browser, "throttle-admin", "Wrong!pass1")).isEqualTo("/login?error=true");
            }
            // Even the right password is refused while locked, with its own message.
            assertThat(submitLogin(browser, "throttle-admin", PASSWORD)).isEqualTo("/login?error=locked");
            assertThat(get(browser, "/login?error=locked").body())
                    .contains("로그인 실패가 너무 많아 잠시 로그인할 수 없습니다.")
                    .doesNotContain("아이디 또는 비밀번호가 올바르지 않습니다.");

            // Locked in the database, so the lock holds across restarts; the count starts again.
            var user = userRepository.findByUsername("throttle-admin").orElseThrow();
            assertThat(user.getFailedLoginCount()).isZero();
            assertThat(user.getLockedUntil()).isAfter(java.time.Instant.now());

            var audit = auditRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).getFirst();
            assertThat(audit.getAction()).isEqualTo("LOGIN_FAILURE");
            assertThat(audit.getDetail()).isEqualTo("ACCOUNT_LOCKED");
        }

        var basic = HttpClient.newHttpClient().send(request("/api/admin/settings")
                .header(HttpHeaders.AUTHORIZATION, "Basic " + Base64.getEncoder()
                        .encodeToString(("throttle-admin:" + PASSWORD).getBytes(StandardCharsets.UTF_8)))
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(basic.statusCode()).isEqualTo(401);
    }

    @Test
    void aSuccessfulSignInClearsTheFailureCount() throws Exception {
        saveAdmin("throttle-recover");
        try (var browser = client()) {
            submitLogin(browser, "throttle-recover", "Wrong!pass1");
            submitLogin(browser, "throttle-recover", "Wrong!pass1");
            assertThat(jdbcTemplate.queryForObject(
                    "select failed_login_count from users where username = 'throttle-recover'", Integer.class)).isEqualTo(2);
            assertThat(submitLogin(browser, "throttle-recover", PASSWORD)).isEqualTo("/admin/dashboard");
            assertThat(jdbcTemplate.queryForObject(
                    "select failed_login_count from users where username = 'throttle-recover'", Integer.class)).isZero();
        }
    }

    @Test
    void aLockedAccountDoesNotBlockOtherAccounts() throws Exception {
        saveAdmin("throttle-target");
        saveAdmin("throttle-other");
        try (var browser = client()) {
            for (int i = 0; i < 3; i++) {
                submitLogin(browser, "throttle-target", "Wrong!pass1");
            }
            assertThat(submitLogin(browser, "throttle-other", PASSWORD)).isEqualTo("/admin/dashboard");
        }
    }

    @Test
    void pagesAllowOnlyTheirOwnScriptsAndStyles() throws Exception {
        saveAdmin("headers-admin");
        try (var browser = client()) {
            var login = get(browser, "/login");
            assertThat(login.headers().firstValue("Content-Security-Policy")).hasValue(SecurityConfig.CONTENT_SECURITY_POLICY);
            assertThat(login.body()).contains("<link rel=\"stylesheet\" href=\"login.css\">").doesNotContain("<style");
            var css = get(browser, "/login.css");
            assertThat(css.statusCode()).isEqualTo(200);
            assertThat(css.headers().firstValue(HttpHeaders.CONTENT_TYPE)).hasValueSatisfying(type -> assertThat(type).startsWith("text/css"));

            assertThat(submitLogin(browser, "headers-admin", PASSWORD)).isEqualTo("/admin/dashboard");
            var dashboard = get(browser, "/admin/dashboard");
            assertThat(dashboard.statusCode()).isEqualTo(200);
            assertThat(dashboard.headers().firstValue("Content-Security-Policy")).hasValue(SecurityConfig.CONTENT_SECURITY_POLICY);
            assertThat(dashboard.body()).contains("href=\"/admin/common-ui/admin.css\"")
                    .doesNotContain("cdn.tailwindcss.com").doesNotContain("<style");
            var adminCss = get(browser, "/admin/common-ui/admin.css");
            assertThat(adminCss.statusCode()).isEqualTo(200);
            assertThat(adminCss.body()).contains("#admin-notice[hidden]{display:none!important}");
        }

        var docs = HttpClient.newHttpClient().send(request("/v3/api-docs").GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(docs.statusCode()).isEqualTo(200);
        assertThat(docs.headers().firstValue("Content-Security-Policy")).isEmpty();
    }

    private void saveAdmin(String username) {
        adminUserRepository.save(new AdminUser(userRepository.save(new User(username, passwordEncoder.encode(PASSWORD))), "ADMIN"));
    }

    /** Submits the login form and returns the redirect target (path and query). */
    private String submitLogin(HttpClient client, String username, String password) throws Exception {
        var loginPage = get(client, "/login");
        var csrf = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(loginPage.body());
        assertThat(csrf.find()).isTrue();
        var response = client.send(request("/login")
                .header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString("username=" + username + "&password="
                        + URLEncoder.encode(password, StandardCharsets.UTF_8)
                        + "&_csrf=" + URLEncoder.encode(csrf.group(1), StandardCharsets.UTF_8)))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(302);
        var location = URI.create(response.headers().firstValue(HttpHeaders.LOCATION).orElseThrow());
        return location.getPath() + (location.getQuery() != null ? "?" + location.getQuery() : "");
    }

    private HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(request(path).header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header(HttpHeaders.USER_AGENT, "Javaboard-Integration-Test");
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    }
}
