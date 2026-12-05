package com.javaboard.domain.attachment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One download of an attachment or opening of an original image (V22 {@code attachment_downloads}): who
 * ({@code userId}, null for a visitor or a purged member), from which address and browser, and when. Kept after the
 * attachment and post are gone (no foreign keys to them; {@code fileName} keeps the name). The caller hands the
 * User-Agent already cut to {@value #MAX_USER_AGENT} characters.
 */
@Entity
@Table(name = "attachment_downloads")
public class AttachmentDownload {

    public static final int MAX_USER_AGENT = 300;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "attachment_id", nullable = false, updatable = false)
    private Long attachmentId;

    @Column(name = "article_id", nullable = false, updatable = false)
    private Long articleId;

    @Column(name = "board_id", nullable = false, updatable = false)
    private Long boardId;

    @Column(name = "file_name", nullable = false, updatable = false)
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_type", nullable = false, updatable = false, length = 10)
    private AccessType accessType;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "ip_address", nullable = false, updatable = false, length = 45)
    private String ipAddress;

    @Column(name = "user_agent", updatable = false, length = MAX_USER_AGENT)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AttachmentDownload() {
    }

    public AttachmentDownload(ArticleAttachment attachment, Long boardId, AccessType accessType, Long userId,
                              String ipAddress, String userAgent) {
        this.attachmentId = attachment.getId();
        this.articleId = attachment.getArticleId();
        this.boardId = boardId;
        this.fileName = attachment.getOriginalName();
        this.accessType = accessType;
        this.userId = userId;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getAttachmentId() { return attachmentId; }
    public Long getArticleId() { return articleId; }
    public Long getBoardId() { return boardId; }
    public String getFileName() { return fileName; }
    public AccessType getAccessType() { return accessType; }
    public Long getUserId() { return userId; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public Instant getCreatedAt() { return createdAt; }
}
