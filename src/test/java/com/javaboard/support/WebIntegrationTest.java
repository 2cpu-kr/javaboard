package com.javaboard.support;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Base for tests that call the running server over HTTP. The database comes from
 * {@code src/test/resources/config/application.yml}: an in-memory H2 schema built by Hibernate, one per Spring
 * context, so test classes with the same configuration share a context (and its data) while a class with its own
 * properties or mock beans gets a fresh database. Use distinct usernames per test class.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class WebIntegrationTest {

    public static final String USER_AGENT = "Javaboard-Integration-Test";
    private static final Pattern LOGIN_FORM_CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    @LocalServerPort
    protected int port;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    /** Each form sign-in records LOGIN_SUCCESS; drop those so audit rows do not build up across tests. */
    @AfterEach
    void deleteLoginAudits() {
        jdbcTemplate.update("DELETE FROM admin_access_logs WHERE action = 'LOGIN_SUCCESS'");
    }

    /** A JSON request to this server. */
    protected HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.USER_AGENT, USER_AGENT)
                .timeout(Duration.ofSeconds(10));
    }

    /** A JSON request signed in with HTTP Basic, or anonymous when {@code username} is null. */
    protected HttpRequest.Builder request(String path, String username, String password) {
        var request = request(path);
        if (username != null) {
            var token = Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
            request.header(HttpHeaders.AUTHORIZATION, "Basic " + token);
        }
        return request;
    }

    /** A request for a page. */
    protected HttpRequest.Builder htmlRequest(String path) {
        return request(path).setHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE);
    }

    /** Sends the request without cookies. */
    protected HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        try (var client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    /** Adds a CSRF token (cookie and header) obtained by the given Basic user, for a request sent without cookies. */
    protected HttpRequest.Builder withCsrf(HttpRequest.Builder request, String username, String password)
            throws IOException, InterruptedException {
        var cookie = send(request("/v3/api-docs", username, password)).headers().allValues(HttpHeaders.SET_COOKIE).stream()
                .flatMap(value -> HttpCookie.parse(value).stream())
                .filter(candidate -> candidate.getName().equals("XSRF-TOKEN"))
                .findFirst().orElseThrow();
        return request.header(HttpHeaders.COOKIE, "XSRF-TOKEN=" + cookie.getValue())
                .header("X-XSRF-TOKEN", cookie.getValue());
    }

    /** A client that keeps cookies, like a browser. */
    protected static HttpClient browser() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    }

    /** The XSRF-TOKEN cookie a {@link #browser()} received. */
    protected static String xsrfToken(HttpClient browser) {
        var cookies = (CookieManager) browser.cookieHandler().orElseThrow();
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                .findFirst().orElseThrow().getValue();
    }

    protected HttpResponse<String> get(HttpClient client, String path) throws IOException, InterruptedException {
        return client.send(htmlRequest(path).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> getJson(HttpClient client, String path) throws IOException, InterruptedException {
        return client.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    /** Opens the login page and submits its form; returns the answer to the submit. */
    protected HttpResponse<String> submitLogin(HttpClient client, String username, String password)
            throws IOException, InterruptedException {
        var loginPage = get(client, "/login");
        assertThat(loginPage.statusCode()).isEqualTo(200);
        var csrf = LOGIN_FORM_CSRF.matcher(loginPage.body());
        assertThat(csrf.find()).isTrue();
        return client.send(htmlRequest("/login")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString("username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
                        + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8)
                        + "&_csrf=" + URLEncoder.encode(csrf.group(1), StandardCharsets.UTF_8)))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    /** Submits the login form and returns where it redirects to (path and query). */
    protected String loginRedirect(HttpClient client, String username, String password)
            throws IOException, InterruptedException {
        var response = submitLogin(client, username, password);
        assertThat(response.statusCode()).isEqualTo(302);
        var location = URI.create(response.headers().firstValue(HttpHeaders.LOCATION).orElseThrow());
        return location.getPath() + (location.getQuery() != null ? "?" + location.getQuery() : "");
    }

    /** Signs the client in with the login form; fails unless it lands on the dashboard. */
    protected void login(HttpClient client, String username, String password) throws IOException, InterruptedException {
        assertThat(loginRedirect(client, username, password)).isEqualTo("/admin/dashboard");
    }

    /** Asserts an RFC 9457 problem answer and returns it for further checks. */
    protected static DocumentContext assertProblemAt(HttpResponse<String> response, int status, String path) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        assertThat(response.headers().firstValue(HttpHeaders.CONTENT_TYPE)).hasValueSatisfying(value ->
                assertThat(value).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE));
        var problem = JsonPath.parse(response.body());
        assertThat(problem.read("$.status", Integer.class)).isEqualTo(status);
        assertThat(problem.read("$.detail", String.class)).isNotBlank();
        assertThat(problem.read("$.instance", String.class)).isEqualTo(path);
        return problem;
    }

    protected static void assertProblem(HttpResponse<String> response, int status, String path, String detail) {
        assertThat(assertProblemAt(response, status, path).read("$.detail", String.class)).isEqualTo(detail);
    }
}
