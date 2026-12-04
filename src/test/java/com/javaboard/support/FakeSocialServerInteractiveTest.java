package com.javaboard.support;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The interactive fake SNS of the dev-only {@code bootRunFakeSns} task: its page asks who signs in, and what the
 * person typed comes back to the site as a code the token and user info endpoints honor. Cancelling answers
 * access_denied, and Apple's answer is a form posting back to the site.
 */
class FakeSocialServerInteractiveTest {

    private static final String CALLBACK = "http://localhost:8080/login/oauth2/code/";
    private static final FakeSocialServer FAKE = FakeSocialServer.interactive(0);
    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(FAKE.baseUrl() + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, Map<String, String> form, String authorization) throws Exception {
        var body = form.entrySet().stream().map(entry -> entry.getKey() + "="
                + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
        var request = HttpRequest.newBuilder(URI.create(FAKE.baseUrl() + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Map<String, String> signIn(String provider, String id, String email, String nickname) {
        var form = new LinkedHashMap<String, String>();
        form.put("state", "state-1");
        form.put("redirect_uri", CALLBACK + provider);
        form.put("id", id);
        form.put("email", email);
        form.put("nickname", nickname);
        return form;
    }

    @Test
    void thePageAsksWhoSignsInAndSaysItIsAFake() throws Exception {
        var page = get("/naver/authorize?state=s%22%3E&redirect_uri=" + URLEncoder.encode(CALLBACK + "naver", StandardCharsets.UTF_8));

        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("개발용 가짜 네이버 로그인", "개발 서버 전용 가짜 SNS", "name=\"id\"",
                "name=\"email\"", "name=\"nickname\"", "value=\"s&quot;&gt;\"").doesNotContain("value=\"s\">");
        assertThat(get("/kakao/authorize?state=s").body()).as("Kakao ids are numbers").containsPattern("name=\"id\" value=\"\\d+\"");
    }

    @Test
    void whatThePersonTypedComesBackAsACodeForTheirProfile() throws Exception {
        var answer = post("/naver/authorize", signIn("naver", "naver-dev-1", "dev1@example.com", "개발회원"), null);

        assertThat(answer.statusCode()).isEqualTo(302);
        var location = answer.headers().firstValue("Location").orElseThrow();
        assertThat(location).startsWith(CALLBACK + "naver?code=").endsWith("&state=state-1");
        var code = location.substring(location.indexOf("code=") + 5, location.indexOf('&'));

        var token = post("/naver/token", Map.of("code", code, "client_id", "naver-client",
                "client_secret", FakeSocialServer.CLIENT_SECRET), null);
        assertThat(token.statusCode()).isEqualTo(200);
        String accessToken = JsonPath.read(token.body(), "$.access_token");
        var user = client.send(HttpRequest.newBuilder(URI.create(FAKE.baseUrl() + "/naver/userinfo"))
                .header("Authorization", "Bearer " + accessToken).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(JsonPath.<String>read(user.body(), "$.response.id")).isEqualTo("naver-dev-1");
        assertThat(JsonPath.<String>read(user.body(), "$.response.email")).isEqualTo("dev1@example.com");
        assertThat(JsonPath.<String>read(user.body(), "$.response.nickname")).isEqualTo("개발회원");
    }

    @Test
    void cancellingAnswersAccessDeniedAndAppleAnswersWithAFormPost() throws Exception {
        var cancelled = post("/google/authorize", signIn("google", "", "", ""), null);
        assertThat(cancelled.headers().firstValue("Location").orElseThrow())
                .isEqualTo(CALLBACK + "google?error=access_denied&state=state-1");

        var apple = signIn("apple", "apple-dev-1", "apple1@example.com", "");
        apple.put("response_mode", "form_post");
        var page = post("/apple/authorize", apple, null);
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("method=\"post\" action=\"" + CALLBACK + "apple\"", "name=\"code\"",
                "name=\"state\" value=\"state-1\"");
    }
}
