package com.javaboard.security;

import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.member.LastLoginService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * After a successful form login, records the last sign-in time and address on the account and a
 * {@code LOGIN_SUCCESS} audit log (who signed in, from where), then hands over to the configured handler
 * (the redirect). Only form login counts: HTTP Basic authenticates every API request, which would turn
 * "last login" into "last API call". A failed write never blocks the sign-in.
 */
public class LastLoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(LastLoginSuccessHandler.class);

    private final LastLoginService lastLoginService;
    private final AdminAccessLogService auditService;
    private final AuthenticationSuccessHandler delegate;

    public LastLoginSuccessHandler(LastLoginService lastLoginService, AdminAccessLogService auditService,
                                   AuthenticationSuccessHandler delegate) {
        this.lastLoginService = lastLoginService;
        this.auditService = auditService;
        this.delegate = delegate;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        if (authentication.getPrincipal() instanceof DatabaseUserPrincipal principal) {
            try {
                lastLoginService.record(principal.getUserId(), request.getRemoteAddr());
            } catch (RuntimeException e) {
                log.warn("Could not record the last login for user id {}", principal.getUserId(), e);
            }
            try {
                auditService.recordLoginSuccess(principal.getUserId(), principal.getAdminUserId(),
                        request.getRemoteAddr(), SecurityFailureAuditor.userAgent(request));
            } catch (RuntimeException e) {
                log.error("Login success audit could not be saved for user id {}", principal.getUserId(), e);
            }
        }
        delegate.onAuthenticationSuccess(request, response, authentication);
    }
}
