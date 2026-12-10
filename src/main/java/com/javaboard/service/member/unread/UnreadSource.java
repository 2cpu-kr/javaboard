package com.javaboard.service.member.unread;

/**
 * Counts a member's unread items of one kind for real, to set the kept count again ({@link UnreadCounters#sync}). The
 * module that owns those items provides it (notifications, messages); the member module never reads their tables.
 */
public interface UnreadSource {

    UnreadKind kind();

    long count(Long userId);
}
