package com.javaboard.dto.policy;

/**
 * A policy document as shown: its plain text ({@code ""} until written) and the day it was last saved
 * ({@code yyyy-MM-dd} in the service time zone, {@code null} until written).
 */
public record PolicyDocumentView(String id, String title, String content, String updatedAt) {

    public boolean written() {
        return !content.isBlank();
    }
}
