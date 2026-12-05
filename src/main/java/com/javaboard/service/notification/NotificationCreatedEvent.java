package com.javaboard.service.notification;

import com.javaboard.domain.notification.NotificationType;

/**
 * A notification was made (published in the transaction that made it). This is where future delivery channels such as
 * web push or app push attach, each honouring the member's {@link NotificationChannelService} choice.
 */
public record NotificationCreatedEvent(Long notificationId, Long userId, NotificationType type) {
}
