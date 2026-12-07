package com.javaboard.security.turnstile;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.service.audit.AuditRecorder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Who must pass the Cloudflare Turnstile check first: a request to a place administrators chose
 * ({@link TurnstileSettings#places()}) from an IP and browser without a valid pass ({@link TurnstilePass}) is sent to
 * {@value #CHALLENGE} and back. Templates reach it as {@code @humanCheck}. Page requests are checked by
 * {@link TurnstileInterceptor}, sign-in form posts by {@link #loginFilter}.
 */
@Component("humanCheck")
public class TurnstileGate {

    public static final String CHALLENGE = "/challenge";

    private final TurnstileSettings settings;
    private final TurnstileVerifier verifier;
    private final AuditRecorder audit;

    public TurnstileGate(TurnstileSettings settings, TurnstileVerifier verifier, AuditRecorder audit) {
        this.settings = settings;
        this.verifier = verifier;
        this.audit = audit;
    }

    public boolean active() {
        return settings.active();
    }

    /** Whether the check is on for the place (active and chosen). */
    public boolean checks(TurnstilePlace place) {
        return settings.active() && settings.places().contains(place);
    }

    public boolean passed(HttpServletRequest request) {
        return !settings.active() || TurnstilePass.valid(request, settings.secretKey());
    }

    /** For templates: whether the current visitor would be sent to the check for this place (e.g. "WRITE"). */
    public boolean required(String place) {
        var request = currentRequest();
        return request != null && checks(TurnstilePlace.valueOf(place)) && !passed(request);
    }

    /** The check page, coming back to {@code next} (a path on this site) afterwards. */
    public static String challengeUrl(String next) {
        return CHALLENGE + "?next=" + URLEncoder.encode(safeNext(next), StandardCharsets.UTF_8);
    }

    /** A path on this site, or "/" for anything else (another host, {@code //host}, a backslash). */
    public static String safeNext(String next) {
        if (next == null || !next.startsWith("/") || next.startsWith("//") || next.contains("\\")
                || next.chars().anyMatch(c -> c < ' ')) {
            return "/";
        }
        return next;
    }

    /** Where to come back after the check of a request that was refused: the page itself, or for a form post the page it came from. */
    public static String returnPath(HttpServletRequest request) {
        if ("GET".equals(request.getMethod())) {
            var query = request.getQueryString();
            return request.getRequestURI() + (query == null ? "" : "?" + query);
        }
        var referer = request.getHeader(HttpHeaders.REFERER);
        try {
            if (referer != null) {
                var uri = URI.create(referer);
                if (request.getServerName().equalsIgnoreCase(uri.getHost())) {
                    return UriComponentsBuilder.fromUri(uri).scheme(null).host(null).port(-1).build().toUriString();
                }
            }
        } catch (IllegalArgumentException ignored) {
            // A malformed Referer: back to the home page.
        }
        return "/";
    }

    /**
     * Checks a token from the check page. Passed (or Cloudflare unavailable, recorded and let through) gives a pass
     * cookie; refused is recorded and the visitor is asked again.
     */
    public boolean pass(HttpServletRequest request, HttpServletResponse response, String token) {
        var result = verifier.verify(settings.secretKey(), token, request.getRemoteAddr());
        if (result == TurnstileVerifier.Result.FAILED) {
            audit.recordSecurityFailure(AuditAction.TURNSTILE_FAILURE, CHALLENGE, "turnstile=failed",
                    request.getRemoteAddr(), request.getHeader(HttpHeaders.USER_AGENT));
            return false;
        }
        if (result == TurnstileVerifier.Result.UNAVAILABLE) {
            audit.recordSecurityFailure(AuditAction.TURNSTILE_UNAVAILABLE, CHALLENGE, "turnstile=unavailable",
                    request.getRemoteAddr(), request.getHeader(HttpHeaders.USER_AGENT));
        }
        TurnstilePass.issue(request, response, settings.secretKey(), settings.passHours());
        return true;
    }

    public String siteKey() {
        return settings.siteKey();
    }

    /**
     * Sends sign-in form posts of {@code place} without a pass to the check (back to {@code loginPage}); put in front of
     * the form login filter.
     */
    public OncePerRequestFilter loginFilter(TurnstilePlace place, String loginPage) {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                return !"POST".equals(request.getMethod()) || !loginPage.equals(request.getServletPath());
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                if (checks(place) && !passed(request)) {
                    response.sendRedirect(request.getContextPath() + challengeUrl(loginPage));
                    return;
                }
                chain.doFilter(request, response);
            }
        };
    }

    private static HttpServletRequest currentRequest() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
    }
}
