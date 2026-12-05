package com.javaboard.service.message;

/** A message was sent to one receiver (published in the sending transaction, e.g. for notifications). */
public record MessageSentEvent(Long messageId, Long senderId, Long receiverId, String title) {
}
