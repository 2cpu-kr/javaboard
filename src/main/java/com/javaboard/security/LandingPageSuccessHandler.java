package com.javaboard.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * Sends a signed-in user to their home page: administrators to the admin dashboard, members to the site home page (with their profile card).
 * Members never land in the admin area.
 */
public class LandingPageSuccessHandler implements AuthenticationSuccessHandler {

    public static final String ADMIN_HOME = "/admin/dashboard";
    public static final String MEMBER_HOME = "/";
    /** Request attribute: a page of this site to land on instead (e.g. the new OTP recovery codes). */
    public static final String NEXT_ATTRIBUTE = "javaboard.login.NEXT";

    private final RedirectStrategy redirects = new DefaultRedirectStrategy();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        redirects.sendRedirect(request, response,
                request.getAttribute(NEXT_ATTRIBUTE) instanceof String next && next.startsWith("/") && !next.startsWith("//")
                        ? next : homeOf(authentication));
    }

    public static String homeOf(Authentication authentication) {
        return authentication != null && authentication.getPrincipal() instanceof DatabaseUserPrincipal principal
                && principal.getAdminUserId() != null ? ADMIN_HOME : MEMBER_HOME;
    }
}
