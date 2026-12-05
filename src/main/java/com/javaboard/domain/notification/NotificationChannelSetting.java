package com.javaboard.domain.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/** A member's choice for one {@link NotificationChannel} (V18 {@code notification_channel_settings}); none means on. */
@Entity
@Table(name = "notification_channel_settings")
public class NotificationChannelSetting {

    @Embeddable
    public static class Key implements Serializable {

        @Column(name = "user_id", nullable = false)
        private Long userId;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 20)
        private NotificationChannel channel;

        protected Key() {
        }

        public Key(Long userId, NotificationChannel channel) {
            this.userId = userId;
            this.channel = channel;
        }

        public Long getUserId() { return userId; }
        public NotificationChannel getChannel() { return channel; }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(userId, key.userId) && channel == key.channel;
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, channel);
        }
    }

    @EmbeddedId
    private Key id;

    @Column(nullable = false)
    private Boolean enabled;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NotificationChannelSetting() {
    }

    public NotificationChannelSetting(Long userId, NotificationChannel channel, boolean enabled) {
        this.id = new Key(userId, channel);
        this.enabled = enabled;
    }

    @PrePersist
    @PreUpdate
    protected void touch() {
        updatedAt = Instant.now();
    }

    public void change(boolean enabled) {
        this.enabled = enabled;
    }

    public NotificationChannel getChannel() { return id.getChannel(); }
    public boolean isEnabled() { return Boolean.TRUE.equals(enabled); }
}
