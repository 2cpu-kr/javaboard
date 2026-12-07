package com.javaboard.domain.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One member level (V32 {@code member_levels}): its number, the name shown next to nicknames and an optional icon
 * (a stored image name). The levels in use are 1 to the highest; level 1 is visitors and restricted members.
 */
@Entity
@Table(name = "member_levels")
public class MemberLevel {

    @Id
    @Column(name = "level_no")
    private Integer levelNo;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(name = "icon_file", length = 64)
    private String iconFile;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MemberLevel() {
    }

    public MemberLevel(int levelNo, String name) {
        this.levelNo = levelNo;
        this.name = name;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Integer getLevelNo() { return levelNo; }
    public String getName() { return name; }
    public String getIconFile() { return iconFile; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void change(String name, String iconFile) {
        this.name = name;
        this.iconFile = iconFile;
    }
}
