package com.javaboard.security.turnstile;

import com.javaboard.domain.common.Sha256;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * The signed cookie {@value #COOKIE} that says this IP and browser passed the Turnstile check until a time: the expiry
 * and an HMAC-SHA256 (keyed with the Turnstile secret key) of the expiry and the SHA-256 of IP + User-Agent. Nothing
 * else is kept, on the server or in the cookie. Another IP or browser, an expired one, or a new secret key needs the
 * check again.
 */
public final class TurnstilePass {

    public static final String COOKIE = "JB_HUMAN";

    private TurnstilePass() {
    }

    public static void issue(HttpServletRequest request, HttpServletResponse response, String secretKey, int hours) {
        long until = Instant.now().plus(Duration.ofHours(hours)).getEpochSecond();
        var cookie = ResponseCookie.from(COOKIE, until + "." + signature(secretKey, until, request))
                .path("/").maxAge(Duration.ofHours(hours)).httpOnly(true).secure(request.isSecure()).sameSite("Lax").build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public static boolean valid(HttpServletRequest request, String secretKey) {
        if (request.getCookies() == null) {
            return false;
        }
        for (var cookie : request.getCookies()) {
            if (COOKIE.equals(cookie.getName()) && valid(cookie.getValue(), secretKey, request)) {
                return true;
            }
        }
        return false;
    }

    private static boolean valid(String value, String secretKey, HttpServletRequest request) {
        int dot = value == null ? -1 : value.indexOf('.');
        if (dot <= 0) {
            return false;
        }
        try {
            long until = Long.parseLong(value.substring(0, dot));
            return until > Instant.now().getEpochSecond() && MessageDigest.isEqual(
                    value.substring(dot + 1).getBytes(StandardCharsets.US_ASCII),
                    signature(secretKey, until, request).getBytes(StandardCharsets.US_ASCII));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String signature(String secretKey, long until, HttpServletRequest request) {
        var visitor = Sha256.hex(request.getRemoteAddr() + "\n" + String.valueOf(request.getHeader(HttpHeaders.USER_AGENT)));
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal((until + "|" + visitor).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is always available", e);
        }
    }
}
