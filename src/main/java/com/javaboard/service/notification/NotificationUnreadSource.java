package com.javaboard.service.notification;

import com.javaboard.repository.notification.NotificationRepository;
import com.javaboard.service.member.unread.UnreadKind;
import com.javaboard.service.member.unread.UnreadSource;
import org.springframework.stereotype.Component;

/** Counts a member's unread notifications for real, to set the kept count again. */
@Component
class NotificationUnreadSource implements UnreadSource {

    private final NotificationRepository notifications;

    NotificationUnreadSource(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    public UnreadKind kind() {
        return UnreadKind.NOTIFICATION;
    }

    @Override
    public long count(Long userId) {
        return notifications.countByUserIdAndReadAtIsNull(userId);
    }
}
