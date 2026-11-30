package com.javaboard.domain.security;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "access_blocks",
    uniqueConstraints = @UniqueConstraint(name = "uq_access_block", columnNames = {"block_type", "block_value"})
)
public class AccessBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "block_type", nullable = false, length = 20)
    private String blockType; // IP, USER 등

    @Column(name = "block_value", nullable = false, length = 100)
    private String blockValue;

    @Column(length = 255)
    private String reason;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AccessBlock() {
    }

    public AccessBlock(String blockType, String blockValue, String reason, Instant expiresAt) {
        this.blockType = blockType;
        this.blockValue = blockValue;
        this.reason = reason;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getBlockType() { return blockType; }
    public String getBlockValue() { return blockValue; }
    public String getReason() { return reason; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void setReason(String reason) { this.reason = reason; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
}
