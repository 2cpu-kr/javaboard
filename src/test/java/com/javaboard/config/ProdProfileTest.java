package com.javaboard.config;

import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.support.WebIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** The production profile: API documentation off, and the session cookie only sent over HTTPS. */
@ActiveProfiles("prod")
class ProdProfileTest extends WebIntegrationTest {

    private static final String PASSWORD = "S3cure!pass";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void apiDocumentationIsOff() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            for (var path : new String[] {"/v3/api-docs", "/swagger-ui.html"}) {
                assertThat(client.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofString()).statusCode())
                        .as(path).isEqualTo(404);
            }
        }
    }

    @Test
    void theSessionCookieIsSecureHttpOnlyAndLax() throws Exception {
        adminUserRepository.save(new AdminUser(userRepository.save(new User("prod-admin", passwordEncoder.encode(PASSWORD))), "ADMIN"));
        try (var client = HttpClient.newHttpClient()) {
            var loginPage = client.send(htmlRequest("/login").GET().build(), HttpResponse.BodyHandlers.ofString());
            var csrf = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(loginPage.body());
            assertThat(csrf.find()).isTrue();
            var cookies = String.join("; ", loginPage.headers().allValues(HttpHeaders.SET_COOKIE).stream()
                    .map(cookie -> cookie.split(";", 2)[0]).toList());
            var response = client.send(htmlRequest("/login")
                    .header(HttpHeaders.COOKIE, cookies)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString("username=prod-admin&password="
                            + URLEncoder.encode(PASSWORD, StandardCharsets.UTF_8)
                            + "&_csrf=" + URLEncoder.encode(csrf.group(1), StandardCharsets.UTF_8)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(302);
            assertThat(response.headers().allValues(HttpHeaders.SET_COOKIE))
                    .filteredOn(cookie -> cookie.startsWith("SESSION="))
                    .singleElement()
                    .satisfies(cookie -> assertThat(cookie).contains("Secure", "HttpOnly", "SameSite=Lax"));
        }
    }

}
