package com.javaboard.security.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

/**
 * A request that came in at {@code /<secret>/admin/...}, shown to the application as {@code /admin/...}: the security
 * chains, controllers and saved sign-in redirects all keep working with the plain admin addresses.
 */
class AdminPathRequest extends HttpServletRequestWrapper {

    private final String prefix;

    AdminPathRequest(HttpServletRequest request, String prefix) {
        super(request);
        this.prefix = prefix;
    }

    @Override
    public String getRequestURI() {
        var uri = super.getRequestURI();
        var context = getContextPath().length();
        return uri.substring(0, context) + uri.substring(context + prefix.length());
    }

    @Override
    public StringBuffer getRequestURL() {
        var url = super.getRequestURL().toString();
        var host = url.substring(0, url.length() - super.getRequestURI().length());
        return new StringBuffer(host).append(getRequestURI());
    }

    @Override
    public String getServletPath() {
        var path = super.getServletPath();
        return path.startsWith(prefix + "/") ? path.substring(prefix.length()) : path;
    }
}
