package com.javaboard.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * The admin area ({@code /admin/**}, {@code /api/admin/**}) for the filters that run before Spring Security: IP and
 * User-Agent blocks never apply there, so a mistaken rule cannot shut administrators out.
 */
public final class AdminArea {

    private AdminArea() {
    }

    /** The request's path without the context path. */
    public static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    public static boolean contains(String path) {
        return path.equals("/admin") || path.startsWith("/admin/") || path.startsWith("/api/admin/");
    }
}
