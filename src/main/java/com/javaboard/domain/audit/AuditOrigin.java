package com.javaboard.domain.audit;

/** Where an audited request came from: the client IP as the server saw it and its User-Agent (either may be null). */
public record AuditOrigin(String ipAddress, String userAgent) {

    public static final AuditOrigin NONE = new AuditOrigin(null, null);
}
