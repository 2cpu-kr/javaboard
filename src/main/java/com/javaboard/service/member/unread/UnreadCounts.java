package com.javaboard.service.member.unread;

/** A member's unread notification and message counts, as kept on their account. */
public record UnreadCounts(long notifications, long messages) {
}
