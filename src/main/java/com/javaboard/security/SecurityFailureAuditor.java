package com.javaboard.security;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.service.audit.AuditRecorder;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

@Component
public class SecurityFailureAuditor {

    private static final Logger log = LoggerFactory.getLogger(SecurityFailureAuditor.class);
    private static final int MAX_USER_AGENT_LENGTH = 512;

    private static final int MAX_TRACKED_ADDRESSES = 10_000;

    private final AuditRecorder auditRecorder;
    private final int maxRecordsPerIpPerMinute;
    private final WindowedCounter recordsByIp;

    /**
     * @param maxRecordsPerIpPerMinute failure records kept per client address per minute; anything beyond is only
     *                                 counted in the application log, so anonymous floods cannot fill the audit table
     */
    public SecurityFailureAuditor(AuditRecorder auditRecorder,
                                  @Value("${javaboard.security.audit.max-failures-per-ip-per-minute:30}") int maxRecordsPerIpPerMinute) {
        this.auditRecorder = auditRecorder;
        this.maxRecordsPerIpPerMinute = maxRecordsPerIpPerMinute;
        this.recordsByIp = new WindowedCounter(Duration.ofMinutes(1), MAX_TRACKED_ADDRESSES, Clock.systemUTC());
    }

    public AuthenticationEntryPoint entryPoint(AuthenticationEntryPoint delegate) {
        return (request, response, exception) -> {
            if (exception instanceof InsufficientAuthenticationException) {
                record(request, AuditAction.ACCESS_DENIED, auditPath(request), "AUTHENTICATION_REQUIRED");
            } else {
                record(request, AuditAction.LOGIN_FAILURE, auditPath(request), authenticationReason(exception));
            }
            delegate.commence(request, response, exception);
        };
    }

    /** Records a refused sign-in on the login page at {@code loginPage} (a fixed path), then hands over. */
    public AuthenticationFailureHandler formLogin(String loginPage, AuthenticationFailureHandler delegate) {
        return (request, response, exception) -> {
            record(request, AuditAction.LOGIN_FAILURE, loginPage, authenticationReason(exception));
            delegate.onAuthenticationFailure(request, response, exception);
        };
    }

    public AccessDeniedHandler accessDenied(AccessDeniedHandler delegate) {
        return (request, response, exception) -> {
            String reason = exception instanceof CsrfException ? "CSRF_REJECTED" : "INSUFFICIENT_PRIVILEGE";
            record(request, AuditAction.ACCESS_DENIED, auditPath(request), reason);
            delegate.handle(request, response, exception);
        };
    }

    private void record(HttpServletRequest request, AuditAction action, String path, String reason) {
        record(action, path, reason, request.getRemoteAddr(), userAgent(request));
    }

    /**
     * Records a failed password check made outside the login form (e.g. confirming an SNS link with the existing
     * account's password), under the same per-address cap. {@code path} must be a fixed path, never the raw request.
     */
    public void recordLoginFailure(String path, String reason, String ipAddress, String userAgent) {
        record(AuditAction.LOGIN_FAILURE, path, reason, ipAddress, userAgent);
    }

    private void record(AuditAction action, String path, String reason, String ipAddress, String userAgent) {
        int recent = recordsByIp.increment(ipAddress);
        if (recent > maxRecordsPerIpPerMinute) {
            if (recent == maxRecordsPerIpPerMinute + 1) {
                log.warn("Too many security failures from {}; not auditing more of them for the rest of the minute",
                        ipAddress);
            }
            return;
        }
        try {
            auditRecorder.recordSecurityFailure(action, path, reason, ipAddress, userAgent);
        } catch (RuntimeException exception) {
            // Preserve the security response even if the audit store is unavailable.
            log.error("Security failure audit could not be saved: action={}, reason={}", action, reason);
        }
    }

    /** The User-Agent header, cut to a safe length and without control characters, for the audit log. */
    public static String userAgent(HttpServletRequest request) {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        if (userAgent == null) {
            return null;
        }
        int[] codePoints = userAgent.codePoints().limit(MAX_USER_AGENT_LENGTH)
                .filter(codePoint -> !Character.isISOControl(codePoint))
                .toArray();
        return new String(codePoints, 0, codePoints.length);
    }

    private static String authenticationReason(AuthenticationException exception) {
        return switch (exception) {
            case BadCredentialsException _, UsernameNotFoundException _ -> "BAD_CREDENTIALS";
            case DisabledException _ -> "ACCOUNT_DISABLED";
            case LockedException _ -> "ACCOUNT_LOCKED";
            default -> "AUTHENTICATION_FAILED";
        };
    }

    private static String auditPath(HttpServletRequest request) {
        // Do not persist raw paths or query strings, which can contain user-supplied secrets.
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return switch (path) {
            case "/api/admin/settings" -> "/api/admin/settings";
            case "/admin/settings" -> "/admin/settings";
            case "/login" -> "/login";
            case "/admin/login" -> "/admin/login";
            default -> {
                if (path.startsWith("/api/")) {
                    yield "/api/**";
                }
                yield path.startsWith("/admin/") ? "/admin/**" : "/**";
            }
        };
    }
}
