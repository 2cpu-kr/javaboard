package com.javaboard.domain.point;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A grant or charge that happens only once per member and target ({@code point_once}, V29): a post read, the sign-in
 * of a day. Its primary key keeps it unique even though the point entries themselves are partitioned.
 */
@Entity
@Table(name = "point_once")
public class PointOnce {

    @EmbeddedId
    private PointOnceId id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PointOnce() {
    }

    public PointOnce(PointOnceId id) {
        this.id = id;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public PointOnceId getId() { return id; }
}
