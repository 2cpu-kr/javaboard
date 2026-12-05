package com.javaboard.dto.policy;

/**
 * A policy document as shown: its plain text ({@code ""} until written), the day it was last saved ({@code yyyy-MM-dd}
 * in the service time zone, {@code null} until written), how it is agreed to ({@code REQUIRED}, {@code OPTIONAL} or
 * {@code NONE}, with its Korean label) and, for an optional agreement, whether administrators switched it on (always
 * {@code true} for the others).
 */
public record PolicyDocumentView(String id, String title, String content, String updatedAt, String consent,
                                 String consentLabel, boolean enabled) {

    public boolean written() {
        return !content.isBlank();
    }

    public boolean required() {
        return "REQUIRED".equals(consent);
    }

    public boolean optional() {
        return "OPTIONAL".equals(consent);
    }
}
