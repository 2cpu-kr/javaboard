package com.javaboard.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.io.IOException;

/**
 * A page form sent after its session ran out (a post written for longer than the session lasts) fails the CSRF check
 * with nobody signed in. Instead of a bare 403 the browser goes to the login page with {@code ?expired}, saying the
 * sign-in ran out (the page's script keeps what was typed, site-ui/post-keep.js). A refused token of a signed-in
 * member, or of a request that is not a page form, is handled by {@code delegate} as before.
 */
public final class ExpiredSignInFormHandler implements AccessDeniedHandler {

    private static final AuthenticationTrustResolver TRUST = new AuthenticationTrustResolverImpl();

    private final String loginPage;
    private final RequestMatcher pageRequests;
    private final AccessDeniedHandler delegate;

    public ExpiredSignInFormHandler(String loginPage, RequestMatcher pageRequests, AccessDeniedHandler delegate) {
        this.loginPage = loginPage;
        this.pageRequests = pageRequests;
        this.delegate = delegate;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException, ServletException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (exception instanceof CsrfException && (authentication == null || TRUST.isAnonymous(authentication))
                && pageRequests.matches(request) && !response.isCommitted()) {
            response.sendRedirect(request.getContextPath() + loginPage + "?expired");
            return;
        }
        delegate.handle(request, response, exception);
    }
}
