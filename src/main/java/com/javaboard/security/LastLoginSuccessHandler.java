package com.javaboard.security;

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
 * Records the last sign-in time and address after a successful form login, then hands over to the
 * configured handler (the redirect). Only form login counts: HTTP Basic authenticates every API request,
 * which would turn "last login" into "last API call". A failed write never blocks the sign-in.
 */
public class LastLoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(LastLoginSuccessHandler.class);

    private final LastLoginService lastLoginService;
    private final AuthenticationSuccessHandler delegate;

    public LastLoginSuccessHandler(LastLoginService lastLoginService, AuthenticationSuccessHandler delegate) {
        this.lastLoginService = lastLoginService;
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
        }
        delegate.onAuthenticationSuccess(request, response, authentication);
    }
}
