package com.javaboard.dto.notification;

import com.javaboard.dto.common.PageNavigation;

import java.util.List;

/** One page of a member's notifications, newest first, with the totals. */
public record NotificationListView(List<NotificationView> items, PageNavigation nav, long total, long unread) {
}
