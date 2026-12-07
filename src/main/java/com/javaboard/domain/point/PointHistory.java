package com.javaboard.domain.point;

import com.javaboard.domain.member.User;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * One change of a member's points ({@code point_histories}; on PostgreSQL partitioned by month of {@code created_at}).
 * A positive entry keeps what is left of it ({@code remainingPoints}) until it is spent or expires at
 * {@code expiresAt} (null = never).
 */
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
    private String entryType;

    @Column(name = "delta_points", nullable = false)
    private Long deltaPoints;

    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter;

    @Column(name = "remaining_points", nullable = false)
    private Long remainingPoints = 0L;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "ref_type", length = 40)
    private String refType;

    @Column(name = "ref_id", length = 100)
    private String refId;

    @Column(name = "ref_action", length = 60)
    private String refAction;

    @Column(name = "board_id")
    private Long boardId;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(nullable = false)
    private Boolean expired = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PointHistory() {
    }

    /**
     * @param remaining what of a positive entry is left to spend (less than {@code delta} when part of it paid a debt)
     */
    public PointHistory(User user, PointEntryType type, long delta, long balanceAfter, long remaining, String description,
                        PointReason reason, String refId, Long boardId, Instant expiresAt) {
        this.user = user;
        this.entryType = type.name();
        this.deltaPoints = delta;
        this.balanceAfter = balanceAfter;
        this.remainingPoints = remaining;
        this.description = description;
        this.refType = reason.refType();
        this.refId = refId;
        this.refAction = reason.name();
        this.boardId = boardId;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    /** Spends up to {@code wanted} of what is left; returns how much it gave. */
    public long spend(long wanted) {
        long taken = Math.min(wanted, remainingPoints);
        remainingPoints -= taken;
        return taken;
    }

    /** Ends the entry's validity: nothing of it is left. Returns how much expired. */
    public long expire() {
        long left = remainingPoints;
        remainingPoints = 0L;
        expired = true;
        return left;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getEntryType() { return entryType; }
    public Long getDeltaPoints() { return deltaPoints; }
    public Long getBalanceAfter() { return balanceAfter; }
    public long getRemainingPoints() { return remainingPoints; }
    public String getDescription() { return description; }
    public String getRefType() { return refType; }
    public String getRefId() { return refId; }
    public String getRefAction() { return refAction; }
    public Long getBoardId() { return boardId; }
    public Instant getExpiresAt() { return expiresAt; }
    public Boolean getExpired() { return expired; }
    public Instant getCreatedAt() { return createdAt; }
}
