package com.javaboard.security;

import com.javaboard.service.block.BlockedAddresses;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Refuses requests from addresses an administrator blocked (/admin/ip-blocks) with 403 and a short page, before any
 * sign-in or page work. The admin area ({@code /admin/**}, {@code /api/admin/**}) is never blocked, so a mistaken rule
 * cannot shut administrators out; its sign-in keeps its own attempt limits ({@link LoginAttemptLimiter}).
 */
@Component
@Order(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 10)
public class IpBlockFilter extends OncePerRequestFilter {

    private static final String PAGE = """
            <!doctype html><html lang="ko"><head><meta charset="utf-8"><title>접근이 차단되었습니다</title></head>
            <body><h1>접근이 차단되었습니다</h1><p>이 주소에서는 사이트를 이용할 수 없습니다.</p></body></html>
            """;

    private final BlockedAddresses blocked;

    public IpBlockFilter(BlockedAddresses blocked) {
        this.blocked = blocked;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        var path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals("/admin") || path.startsWith("/admin/") || path.startsWith("/api/admin/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!blocked.isBlocked(request.getRemoteAddr())) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType("text/html;charset=UTF-8");
        response.getOutputStream().write(PAGE.getBytes(StandardCharsets.UTF_8));
    }
}
