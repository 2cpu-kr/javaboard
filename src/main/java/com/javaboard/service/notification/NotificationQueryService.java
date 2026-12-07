package com.javaboard.service.notification;

import com.javaboard.domain.notification.Notification;
import com.javaboard.dto.common.PageNavigation;
import com.javaboard.dto.notification.NotificationListView;
import com.javaboard.dto.notification.NotificationView;
import com.javaboard.repository.notification.NotificationRepository;
import com.javaboard.service.member.MemberDisplayNames;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/** A member's notifications page (one names query per page) and unread count. */
@Service
public class NotificationQueryService {

    public static final int PAGE_SIZE = 20;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final NotificationRepository notifications;
    private final MemberDisplayNames names;
    private final DisplayTime displayTime;

    public NotificationQueryService(NotificationRepository notifications, MemberDisplayNames names, DisplayTime displayTime) {
        this.notifications = notifications;
        this.names = names;
        this.displayTime = displayTime;
    }

    /** Page {@code page} (1-based; past the end shows the last page). */
    @Transactional(readOnly = true)
    public NotificationListView page(Long memberId, int page) {
        var result = notifications.findByUserId(memberId, PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE, NEWEST_FIRST));
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            result = notifications.findByUserId(memberId, PageRequest.of(result.getTotalPages() - 1, PAGE_SIZE, NEWEST_FIRST));
        }
        var actors = names.of(result.getContent().stream().map(Notification::getActorId).toList());
        var items = result.getContent().stream().map(notification -> new NotificationView(notification.getId(),
                notification.getType().name(), notification.getType().label(),
                actorOf(notification, actors), notification.getType().sentence(),
                notification.getSummary(), notification.getType().opensInMessageWindow(), notification.isRead(),
                displayTime.formatShort(notification.getCreatedAt()))).toList();
        return new NotificationListView(items, PageNavigation.of(result.getNumber() + 1, result.getTotalPages()),
                result.getTotalElements(), unreadCount(memberId));
    }

    private static String actorOf(Notification notification, Map<Long, String> actors) {
        var label = notification.getType().actorLabel();
        return label != null ? label : MemberDisplayNames.nameOf(actors, notification.getActorId());
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long memberId) {
        return notifications.countByUserIdAndReadAtIsNull(memberId);
    }
}
