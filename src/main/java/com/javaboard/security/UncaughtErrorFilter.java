package com.javaboard.security;

import com.javaboard.service.errorlog.ServerErrorLog;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Records the errors no controller handler caught (a filter, a page template failing while it is written) in the
 * error records ({@link ServerErrorLog}) before the server answers 500. The first filter of every request.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UncaughtErrorFilter extends OncePerRequestFilter {

    private final ServerErrorLog serverErrors;

    public UncaughtErrorFilter(ServerErrorLog serverErrors) {
        this.serverErrors = serverErrors;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException | Error error) {
            serverErrors.record(request, error instanceof ServletException servlet && servlet.getRootCause() != null
                    ? servlet.getRootCause() : error, HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            throw error;
        }
    }
}
