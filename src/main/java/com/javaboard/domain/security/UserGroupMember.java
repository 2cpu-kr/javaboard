package com.javaboard.domain.security;

import com.javaboard.domain.member.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "user_group_members")
public class UserGroupMember {

    @EmbeddedId
    private UserGroupMemberId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("groupId")
    @JoinColumn(name = "group_id", nullable = false)
    private UserGroup group;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected UserGroupMember() {
    }

    public UserGroupMember(User user, UserGroup group) {
        this.user = user;
        this.group = group;
        this.id = new UserGroupMemberId(user.getId(), group.getId());
    }

    @PrePersist
    protected void onCreate() {
        if (this.id == null && this.user != null && this.group != null) {
            this.id = new UserGroupMemberId(this.user.getId(), this.group.getId());
        }
        if (this.assignedAt == null) {
            this.assignedAt = Instant.now();
        }
    }

    public UserGroupMemberId getId() { return id; }
    public User getUser() { return user; }
    public UserGroup getGroup() { return group; }
    public Instant getAssignedAt() { return assignedAt; }
}
