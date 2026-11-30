package com.javaboard.domain.security;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "acl_policies",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_acl_rule",
        columnNames = {"resource_type", "resource_key", "action", "subject_type", "subject_key"}
    )
)
public class AclPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_type", nullable = false, length = 50)
    private String resourceType;

    @Column(name = "resource_key", nullable = false, length = 100)
    private String resourceKey;

    @Column(nullable = false, length = 30)
    private String action;

    @Column(name = "subject_type", nullable = false, length = 20)
    private String subjectType; // ROLE, GROUP, USER

    @Column(name = "subject_key", nullable = false, length = 100)
    private String subjectKey;

    @Column(nullable = false, length = 10)
    private String effect = "ALLOW"; // ALLOW, DENY

    @Column(nullable = false)
    private Integer priority = 100;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AclPolicy() {
    }

    public AclPolicy(String resourceType, String resourceKey, String action,
                     String subjectType, String subjectKey, String effect, Integer priority) {
        this.resourceType = resourceType;
        this.resourceKey = resourceKey;
        this.action = action;
        this.subjectType = subjectType;
        this.subjectKey = subjectKey;
        this.effect = effect != null ? effect : "ALLOW";
        this.priority = priority != null ? priority : 100;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getResourceType() { return resourceType; }
    public String getResourceKey() { return resourceKey; }
    public String getAction() { return action; }
    public String getSubjectType() { return subjectType; }
    public String getSubjectKey() { return subjectKey; }
    public String getEffect() { return effect; }
    public Integer getPriority() { return priority; }
    public Instant getCreatedAt() { return createdAt; }

    public void setEffect(String effect) { this.effect = effect; }
    public void setPriority(Integer priority) { this.priority = priority; }
}
