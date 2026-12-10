package com.javaboard.domain.notification;

import com.javaboard.domain.common.Summary;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One notification for a member (V18 {@code notifications}): what happened ({@link NotificationType}), who caused it,
 * where it leads and the start of its title or text as they were then. {@code readAt} is {@code null} until opened.
 */
@Entity
@Table(name = "notifications")
public class Notification {

    /** The longest summary kept. */
    public static final int SUMMARY_LENGTH = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 20)
    private NotificationType type;

    @Column(name = "actor_id")
    private Long actorId;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(nullable = false, length = 300)
    private String link;

    @Column(nullable = false, length = SUMMARY_LENGTH)
    private String summary;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(Long userId, NotificationType type, Long actorId, Long targetId, String link, String summary) {
        this.userId = userId;
        this.type = type;
        this.actorId = actorId;
        this.targetId = targetId;
        this.link = link;
        this.summary = Summary.of(summary, SUMMARY_LENGTH);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    /** Marks it read the first time. */
    /** Marks it read; whether it was unread. */
    public boolean markRead(Instant now) {
        if (readAt == null) {
            readAt = now;
            return true;
        }
        return false;
    }

    public boolean belongsTo(Long memberId) {
        return userId.equals(memberId);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public NotificationType getType() { return type; }
    public Long getActorId() { return actorId; }
    public Long getTargetId() { return targetId; }
    public String getLink() { return link; }
    public String getSummary() { return summary; }
    public Instant getReadAt() { return readAt; }
    public boolean isRead() { return readAt != null; }
    public Instant getCreatedAt() { return createdAt; }
}
