package com.javaboard.domain.menu;

import com.javaboard.domain.common.GroupedItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Where an admin menu sits in the sidebar (V28 {@code admin_menu_positions}): its group ({@code null} = above every
 * group) and its order. The menu itself is declared by its controllers ({@code @AdminMenu}).
 */
@Entity
@Table(name = "admin_menu_positions")
public class AdminMenuPosition implements GroupedItem {

    @Id
    @Column(name = "menu_key", length = 50)
    private String menuKey;

    @Column(name = "group_id")
    private Long groupId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AdminMenuPosition() {
    }

    public AdminMenuPosition(String menuKey) {
        this.menuKey = menuKey;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getMenuKey() { return menuKey; }

    @Override
    public Long getGroupId() { return groupId; }

    @Override
    public int getSortOrder() { return sortOrder; }

    @Override
    public void placeIn(Long groupId, int sortOrder) {
        this.groupId = groupId;
        this.sortOrder = sortOrder;
    }

    @Override
    public void moveTo(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
