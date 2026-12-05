package com.javaboard.domain.message;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class MessageBlockId implements Serializable {

    @Column(name = "blocker_id")
    private Long blockerId;

    @Column(name = "blocked_id")
    private Long blockedId;

    protected MessageBlockId() {
    }

    public MessageBlockId(Long blockerId, Long blockedId) {
        this.blockerId = blockerId;
        this.blockedId = blockedId;
    }

    public Long getBlockerId() { return blockerId; }
    public Long getBlockedId() { return blockedId; }

    @Override
    public boolean equals(Object other) {
        return other instanceof MessageBlockId that && Objects.equals(blockerId, that.blockerId)
                && Objects.equals(blockedId, that.blockedId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(blockerId, blockedId);
    }
}
