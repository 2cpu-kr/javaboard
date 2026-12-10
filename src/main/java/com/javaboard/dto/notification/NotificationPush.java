package com.javaboard.dto.notification;

/**
 * A notification as a push message for the member's devices.
 *
 * @param title the kind, such as "댓글"
 * @param text  who did what, and about which post or text
 * @param link  where it leads (a site path)
 */
public record NotificationPush(Long notificationId, Long userId, String title, String text, String link) {
}
