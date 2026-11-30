package com.javaboard.domain.point;

import com.javaboard.domain.member.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "point_histories")
public class PointHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "entry_type", nullable = false, length = 20)
    private String entryType; // EARN, USE, EXPIRE, ADJUST, CANCEL

    @Column(name = "delta_points", nullable = false)
    private Long deltaPoints;

    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "ref_type", length = 40)
    private String refType;

    @Column(name = "ref_id", length = 100)
    private String refId;

    @Column(name = "ref_action", length = 60)
    private String refAction;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(nullable = false)
    private Boolean expired = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PointHistory() {
    }

    public PointHistory(User user, String entryType, Long deltaPoints, Long balanceAfter,
                        String description, String refType, String refId, String refAction, Instant expiresAt) {
        this.user = user;
        this.entryType = entryType;
        this.deltaPoints = deltaPoints;
        this.balanceAfter = balanceAfter;
        this.description = description;
        this.refType = refType;
        this.refId = refId;
        this.refAction = refAction;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getEntryType() { return entryType; }
    public Long getDeltaPoints() { return deltaPoints; }
    public Long getBalanceAfter() { return balanceAfter; }
    public String getDescription() { return description; }
    public String getRefType() { return refType; }
    public String getRefId() { return refId; }
    public String getRefAction() { return refAction; }
    public Instant getExpiresAt() { return expiresAt; }
    public Boolean getExpired() { return expired; }
    public Instant getCreatedAt() { return createdAt; }

    public void setExpired(Boolean expired) { this.expired = expired; }
}
