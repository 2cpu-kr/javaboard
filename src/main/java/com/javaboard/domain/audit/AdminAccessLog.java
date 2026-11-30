package com.javaboard.domain.audit;

import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "admin_access_logs")
public class AdminAccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_user_id")
    private AdminUser adminUser;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(nullable = false, length = 255)
    private String path;

    @Column(name = "target_type", length = 50)
    private String targetType;

    @Column(name = "target_id", length = 100)
    private String targetId;

    @Column(nullable = false)
    private Boolean success = true;

    @Column(name = "ip_address", length = 100)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @Column(columnDefinition = "TEXT")
    private String detail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AdminAccessLog() {
    }

    public AdminAccessLog(User user, AdminUser adminUser, String action, String httpMethod,
                          String path, String targetType, String targetId, Boolean success,
                          String ipAddress, String userAgent, String detail) {
        this.user = user;
        this.adminUser = adminUser;
        this.action = action;
        this.httpMethod = httpMethod;
        this.path = path;
        this.targetType = targetType;
        this.targetId = targetId;
        this.success = success != null ? success : true;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.detail = detail;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public AdminUser getAdminUser() { return adminUser; }
    public String getAction() { return action; }
    public String getHttpMethod() { return httpMethod; }
    public String getPath() { return path; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public Boolean getSuccess() { return success; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public String getDetail() { return detail; }
    public Instant getCreatedAt() { return createdAt; }
}
