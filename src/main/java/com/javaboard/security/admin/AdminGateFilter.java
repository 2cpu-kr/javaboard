package com.javaboard.security.admin;

import com.javaboard.security.AdminArea;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

/**
 * The door of the admin area, before every other filter that looks at it (IP and User-Agent blocks, Spring Security).
 * With a secret path ({@link AdminAccess#prefix()}) it serves {@code /<secret>/admin/**} as {@code /admin/**}
 * ({@link AdminPathRequest}), writes the secret into redirects ({@link AdminLinks}) and page links ({@link AdminLinkBuilder}),
 * and answers the plain {@code /admin/**} and {@code /api/admin/**} with 404, as if there were no admin area. A client
 * outside the allowed addresses gets the same 404. The check uses the decoded, normalised path, so
 * {@code /%61dmin} or {@code /x/../admin} cannot slip past it.
 */
@Component
@Order(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 20)
public class AdminGateFilter extends OncePerRequestFilter {

    private final AdminAccess access;

    public AdminGateFilter(AdminAccess access) {
        this.access = access;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var prefix = access.prefix();
        HttpServletRequest served = request;
        HttpServletResponse answer = response;
        if (!prefix.isEmpty()) {
            answer = new AdminLinks(response, request, access);
            var path = decodedPath(request);
            if (path.startsWith(prefix + "/") && AdminArea.path(request).startsWith(prefix + "/")) {
                served = new AdminPathRequest(request, prefix);
                if (!AdminArea.contains(decodedPath(served))) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
            } else if (AdminArea.contains(path)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }
        if (AdminArea.contains(decodedPath(served)) && !access.allows(request.getRemoteAddr())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        chain.doFilter(served, answer);
    }

    /** The path the application maps, decoded and with {@code .} and {@code ..} resolved by the server. */
    private static String decodedPath(HttpServletRequest request) {
        return request.getServletPath() + Objects.toString(request.getPathInfo(), "");
    }
}
