package com.javaboard.domain.presence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One current visitor (V14): a hashed visitor key and the time of their last page request. */
@Entity
@Table(name = "current_visitors")
public class CurrentVisitor {

    @Id
    @Column(name = "visitor_key", length = 64, nullable = false)
    private String visitorKey;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    protected CurrentVisitor() {
    }

    public CurrentVisitor(String visitorKey, Instant lastSeenAt) {
        this.visitorKey = visitorKey;
        this.lastSeenAt = lastSeenAt;
    }

    public String getVisitorKey() { return visitorKey; }
    public Instant getLastSeenAt() { return lastSeenAt; }
}
