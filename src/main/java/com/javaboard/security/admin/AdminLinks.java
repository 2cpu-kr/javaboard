package com.javaboard.security.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.http.HttpHeaders;

import java.io.IOException;

/**
 * Puts the secret path in front of admin addresses in redirects and {@code Location} headers (links in templates get
 * it from {@link AdminLinkBuilder}, as Spring Security turns {@code encodeURL} off). Relative addresses such as the admin
 * scripts' {@code ../api/admin/...} already resolve under the secret path; other addresses are left alone.
 */
class AdminLinks extends HttpServletResponseWrapper {

    private final AdminAccess access;
    private final String context;
    private final String serverName;

    AdminLinks(HttpServletResponse response, HttpServletRequest request, AdminAccess access) {
        super(response);
        this.access = access;
        this.context = request.getContextPath();
        this.serverName = request.getServerName();
    }

    @Override
    public String encodeURL(String url) {
        return super.encodeURL(secret(url));
    }

    @Override
    public String encodeRedirectURL(String url) {
        return super.encodeRedirectURL(secret(url));
    }

    @Override
    public void sendRedirect(String location) throws IOException {
        super.sendRedirect(secret(location));
    }

    @Override
    public void setHeader(String name, String value) {
        super.setHeader(name, HttpHeaders.LOCATION.equalsIgnoreCase(name) ? secret(value) : value);
    }

    @Override
    public void addHeader(String name, String value) {
        super.addHeader(name, HttpHeaders.LOCATION.equalsIgnoreCase(name) ? secret(value) : value);
    }

    private String secret(String url) {
        return access.secret(url, context, serverName);
    }
}
