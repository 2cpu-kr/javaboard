package com.javaboard.security;

import com.javaboard.service.errorlog.NotFoundCounter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

import java.io.IOException;

/**
 * Answers 404 instead of "sign in first" when a visitor who is not signed in asks for an address that no page has
 * (crawlers probing {@code /wp-admin}, {@code /.env}...), and counts it per client address ({@link NotFoundCounter}).
 * It acts only on a request the chain has already refused, so it never opens anything: a page that exists still sends
 * the visitor to sign in. "No page" means no controller mapping; files are not looked up, so a refused request for a
 * file is a 404 whether the file exists or not, which tells nothing either way.
 */
@Component
public class UnknownAddresses {

    private static final AuthenticationTrustResolver TRUST = new AuthenticationTrustResolverImpl();

    private final ObjectProvider<HandlerMapping> pages;
    private final NotFoundCounter notFound;

    public UnknownAddresses(@Qualifier("requestMappingHandlerMapping") ObjectProvider<HandlerMapping> pages,
                            NotFoundCounter notFound) {
        this.pages = pages;
        this.notFound = notFound;
    }

    /** A filter for a security chain, placed just before its authorization filter. */
    public OncePerRequestFilter filter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                try {
                    chain.doFilter(request, response);
                } catch (AccessDeniedException refused) {
                    if (response.isCommitted() || !signedOut() || hasPage(request)) {
                        throw refused;
                    }
                    notFound.count(request);
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                }
            }
        };
    }

    private static boolean signedOut() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || TRUST.isAnonymous(authentication);
    }

    /** Whether a controller answers the address; when in doubt (a lookup error) it does. */
    boolean hasPage(HttpServletRequest request) {
        var mapping = pages.getIfAvailable();
        if (mapping == null) {
            return true;
        }
        Object parsed = request.getAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
        try {
            ServletRequestPathUtils.parseAndCache(request);
            return mapping.getHandler(request) != null;
        } catch (Exception wrongMethodOrMediaType) {
            return true;
        } finally {
            if (parsed == null) {
                ServletRequestPathUtils.clearParsedRequestPath(request);
            } else {
                request.setAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE, parsed);
            }
        }
    }
}
