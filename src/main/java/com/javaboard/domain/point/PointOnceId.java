package com.javaboard.domain.point;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

/** What may happen only once for a member: a reason and its target (the post read, the day signed in). */
@Embeddable
public class PointOnceId implements Serializable {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "ref_type", nullable = false, length = 40)
    private String refType;

    @Column(name = "ref_id", nullable = false, length = 100)
    private String refId;

    @Column(name = "ref_action", nullable = false, length = 60)
    private String refAction;

    protected PointOnceId() {
    }

    public PointOnceId(Long userId, PointReason reason, String refId) {
        this.userId = userId;
        this.refType = reason.refType();
        this.refId = refId;
        this.refAction = reason.name();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PointOnceId id && Objects.equals(userId, id.userId) && Objects.equals(refType, id.refType)
                && Objects.equals(refId, id.refId) && Objects.equals(refAction, id.refAction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, refType, refId, refAction);
    }
}
