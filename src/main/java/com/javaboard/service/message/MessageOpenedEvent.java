package com.javaboard.service.message;

/** The receiver opened a message they received (published in the reading transaction). */
public record MessageOpenedEvent(Long messageId, Long receiverId) {
}
