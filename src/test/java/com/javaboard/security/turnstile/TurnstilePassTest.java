package com.javaboard.security.turnstile;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** The signed pass cookie: valid for the same IP, browser and secret key until it expires. */
class TurnstilePassTest {

    private static MockHttpServletRequest request(String ip, String agent) {
        var request = new MockHttpServletRequest();
        request.setRemoteAddr(ip);
        request.addHeader(HttpHeaders.USER_AGENT, agent);
        return request;
    }

    private static Cookie issued(String secret) {
        var response = new MockHttpServletResponse();
        TurnstilePass.issue(request("10.0.0.1", "Browser/1"), response, secret, 2);
        var header = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header).startsWith(TurnstilePass.COOKIE + "=").contains("HttpOnly", "SameSite=Lax", "Max-Age=7200")
                .doesNotContain("10.0.0.1", "Browser");
        return new Cookie(TurnstilePass.COOKIE, header.substring(header.indexOf('=') + 1, header.indexOf(';')));
    }

    private static boolean valid(Cookie cookie, String ip, String agent, String secret) {
        var request = request(ip, agent);
        request.setCookies(cookie);
        return TurnstilePass.valid(request, secret);
    }

    @Test
    void aPassBelongsToItsIpBrowserAndKey() {
        var cookie = issued("secret-1");
        assertThat(valid(cookie, "10.0.0.1", "Browser/1", "secret-1")).isTrue();
        assertThat(valid(cookie, "10.0.0.2", "Browser/1", "secret-1")).as("another IP").isFalse();
        assertThat(valid(cookie, "10.0.0.1", "Browser/2", "secret-1")).as("another browser").isFalse();
        assertThat(valid(cookie, "10.0.0.1", "Browser/1", "secret-2")).as("a new secret key").isFalse();
    }

    @Test
    void expiredOrForgedPassesAreRefused() {
        var cookie = issued("secret-1");
        var signature = cookie.getValue().substring(cookie.getValue().indexOf('.'));
        assertThat(valid(new Cookie(TurnstilePass.COOKIE, "1000" + signature), "10.0.0.1", "Browser/1", "secret-1")).isFalse();
        assertThat(valid(new Cookie(TurnstilePass.COOKIE, "9999999999.abc"), "10.0.0.1", "Browser/1", "secret-1")).isFalse();
        assertThat(valid(new Cookie(TurnstilePass.COOKIE, "nonsense"), "10.0.0.1", "Browser/1", "secret-1")).isFalse();
        assertThat(TurnstilePass.valid(request("10.0.0.1", "Browser/1"), "secret-1")).as("no cookie").isFalse();
    }

    @Test
    void aPassGivenWhileCloudflareWasUnavailableIsShortAndOnlyLimited() {
        var response = new MockHttpServletResponse();
        TurnstilePass.issueLimited(request("10.0.0.1", "Browser/1"), response, "secret-1", 10);
        var header = response.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(header).contains("Max-Age=600", ".L.");
        var cookie = new Cookie(TurnstilePass.COOKIE, header.substring(header.indexOf('=') + 1, header.indexOf(';')));
        var request = request("10.0.0.1", "Browser/1");
        request.setCookies(cookie);
        assertThat(TurnstilePass.level(request, "secret-1")).isEqualTo(TurnstilePass.Level.LIMITED);
        assertThat(TurnstilePass.valid(request, "secret-1")).as("not a real pass").isFalse();

        var forged = new Cookie(TurnstilePass.COOKIE, cookie.getValue().replace(".L.", "."));
        var dropped = request("10.0.0.1", "Browser/1");
        dropped.setCookies(forged);
        assertThat(TurnstilePass.level(dropped, "secret-1")).as("dropping the mark breaks the signature")
                .isEqualTo(TurnstilePass.Level.NONE);

        var full = issued("secret-1");
        var both = request("10.0.0.1", "Browser/1");
        both.setCookies(cookie, full);
        assertThat(TurnstilePass.level(both, "secret-1")).isEqualTo(TurnstilePass.Level.FULL);
    }

    @Test
    void onlyPathsOnThisSiteAreReturnedTo() {
        assertThat(TurnstileGate.safeNext("/boards/free?page=2")).isEqualTo("/boards/free?page=2");
        assertThat(TurnstileGate.safeNext("https://evil.example/")).isEqualTo("/");
        assertThat(TurnstileGate.safeNext("//evil.example/")).isEqualTo("/");
        assertThat(TurnstileGate.safeNext("/\\evil.example")).isEqualTo("/");
        assertThat(TurnstileGate.safeNext(null)).isEqualTo("/");
    }
}
