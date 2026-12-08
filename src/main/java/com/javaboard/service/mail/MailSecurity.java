package com.javaboard.service.mail;

/** How the connection to the SMTP server is protected. */
public enum MailSecurity {
    /** Plain connection upgraded with STARTTLS (port 587). */
    STARTTLS("STARTTLS"),
    /** TLS from the start (port 465). */
    SSL("SSL/TLS"),
    /** No protection (only for a server on the same machine or network). */
    NONE("없음");

    private final String label;

    MailSecurity(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
