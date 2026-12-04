package com.javaboard.security;

import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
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
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Sessions end once the account's password changes, for administrators and members alike. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:credential-session-test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CredentialSessionGuardTest {

    /** Each form sign-in records LOGIN_SUCCESS; drop those so audit rows do not build up across tests. */
    @AfterEach
    void deleteLoginAudits() {
        jdbcTemplate.update("DELETE FROM admin_access_logs WHERE action = 'LOGIN_SUCCESS'");
    }

    private static final String PASSWORD = "test-password";
    private static final String NEW_PASSWORD = "N3w!password";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void changingAnAdminPasswordEndsThatAdminsSessionsButNotTheEditors() throws Exception {
        saveAdmin("guard-super", "SUPER_ADMIN");
        var target = saveAdmin("guard-admin", "ADMIN");
        try (var editor = client(); var victim = client()) {
            login(editor, "guard-super", PASSWORD);
            login(victim, "guard-admin", PASSWORD);
            assertThat(get(victim, "/admin/dashboard").statusCode()).isEqualTo(200);

            var response = putPassword(editor, target.getId());
            assertThat(response.statusCode()).as(response.body()).isEqualTo(200);

            var page = get(victim, "/admin/dashboard");
            assertThat(page.statusCode()).isEqualTo(302);
            assertThat(URI.create(page.headers().firstValue(HttpHeaders.LOCATION).orElseThrow()).getPath()).isEqualTo("/login");
            assertThat(getJson(victim, "/api/admin/settings").statusCode()).isEqualTo(401);
            assertThat(get(editor, "/admin/dashboard").statusCode()).isEqualTo(200);

            // The new password works; the old one does not.
            try (var fresh = client()) {
                login(fresh, "guard-admin", NEW_PASSWORD);
                assertThat(get(fresh, "/admin/dashboard").statusCode()).isEqualTo(200);
            }
        }
    }

    @Test
    void changingYourOwnPasswordKeepsThisSessionAndEndsTheOthers() throws Exception {
        var self = saveAdmin("guard-self", "SUPER_ADMIN");
        try (var current = client(); var other = client()) {
            login(current, "guard-self", PASSWORD);
            login(other, "guard-self", PASSWORD);

            var response = putPassword(current, self.getId());
            assertThat(response.statusCode()).as(response.body()).isEqualTo(200);

            assertThat(get(current, "/admin/dashboard").statusCode()).isEqualTo(200);
            assertThat(get(other, "/admin/dashboard").statusCode()).isEqualTo(302);
        }
    }

    @Test
    void changingAMemberPasswordEndsTheMembersSession() throws Exception {
        var member = userRepository.save(new User("guard-member", passwordEncoder.encode(PASSWORD)));
        try (var browser = client()) {
            login(browser, "guard-member", PASSWORD);
            // Signed in but not an administrator.
            assertThat(get(browser, "/admin/dashboard").statusCode()).isEqualTo(403);

            jdbcTemplate.update("update users set password_hash = ? where id = ?", passwordEncoder.encode(NEW_PASSWORD), member.getId());

            var page = get(browser, "/admin/dashboard");
            assertThat(page.statusCode()).isEqualTo(302);
            assertThat(URI.create(page.headers().firstValue(HttpHeaders.LOCATION).orElseThrow()).getPath()).isEqualTo("/login");
        }
    }

    @Test
    void blockingOrWithdrawingAMemberEndsTheMembersSession() throws Exception {
        for (var status : List.of("BLOCKED", "WITHDRAWN")) {
            var member = userRepository.save(new User("guard-" + status.toLowerCase(), passwordEncoder.encode(PASSWORD)));
            try (var browser = client()) {
                login(browser, member.getUsername(), PASSWORD);
                assertThat(get(browser, "/admin/dashboard").statusCode()).isEqualTo(403);

                jdbcTemplate.update("update users set status = ? where id = ?", status, member.getId());

                var page = get(browser, "/admin/dashboard");
                assertThat(page.statusCode()).as(status).isEqualTo(302);
                assertThat(URI.create(page.headers().firstValue(HttpHeaders.LOCATION).orElseThrow()).getPath())
                        .isEqualTo("/login");
            }
        }
    }

    @Test
    void sessionsStaySignedInWhileThePasswordIsUnchanged() throws Exception {
        saveAdmin("guard-steady", "ADMIN");
        try (var browser = client()) {
            login(browser, "guard-steady", PASSWORD);
            for (int i = 0; i < 3; i++) {
                assertThat(get(browser, "/admin/dashboard").statusCode()).isEqualTo(200);
                assertThat(getJson(browser, "/api/admin/settings").statusCode()).isEqualTo(200);
            }
        }
    }

    private AdminUser saveAdmin(String username, String role) {
        return adminUserRepository.save(new AdminUser(userRepository.save(new User(username, passwordEncoder.encode(PASSWORD))), role));
    }

    private HttpResponse<String> putPassword(HttpClient client, Long adminUserId) throws Exception {
        // Loading the page sets the XSRF-TOKEN cookie for the session.
        assertThat(get(client, "/admin/users").statusCode()).isEqualTo(200);
        var cookies = (CookieManager) client.cookieHandler().orElseThrow();
        var token = cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("XSRF-TOKEN")).findFirst().orElseThrow().getValue();
        return client.send(request("/api/admin/users/" + adminUserId)
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header("X-XSRF-TOKEN", token)
                .PUT(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s@example.com","password":"%s"}
                        """.formatted("guard-" + adminUserId, NEW_PASSWORD)))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private void login(HttpClient client, String username, String password) throws Exception {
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
        assertThat(response.headers().firstValue(HttpHeaders.LOCATION)).hasValueSatisfying(value ->
                assertThat(URI.create(value).getPath()).isEqualTo("/admin/dashboard"));
    }

    private HttpResponse<String> get(HttpClient client, String path) throws Exception {
        return client.send(request(path).header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getJson(HttpClient client, String path) throws Exception {
        return client.send(request(path).header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header(HttpHeaders.USER_AGENT, "Javaboard-Integration-Test")
                .timeout(Duration.ofSeconds(10));
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    }
}
