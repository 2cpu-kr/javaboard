package com.javaboard.domain.banner;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * A group of banners shown together in one {@link BannerSlot} ({@code banner_groups}), e.g. "메인 상단 광고". The code
 * is fixed once created. Several groups may share a slot; they are shown in their sort order.
 */
@Entity
@Table(name = "banner_groups")
public class BannerGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BannerSlot slot;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BannerGroup() {
    }

    public BannerGroup(String code, String name, String description, BannerSlot slot, int sortOrder, boolean active) {
        this.code = code;
        change(name, description, slot, sortOrder, active);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void change(String name, String description, BannerSlot slot, int sortOrder, boolean active) {
        this.name = name;
        this.description = description;
        this.slot = slot;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BannerSlot getSlot() { return slot; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return Boolean.TRUE.equals(active); }
    public Instant getCreatedAt() { return createdAt; }
}
