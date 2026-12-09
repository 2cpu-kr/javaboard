package com.javaboard.domain.errorlog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One unexpected server error (V47 {@code error_logs}): the request that met it (method, path without the query
 * string, the signed-in account or none, address and browser) and the exception (type, message and stack trace, cut to
 * their column lengths by the caller). {@code userId} becomes null when the member is purged.
 */
@Entity
@Table(name = "error_logs")
public class ServerError {

    public static final int MAX_PATH = 300;
    public static final int MAX_TYPE = 200;
    public static final int MAX_MESSAGE = 1000;
    public static final int MAX_STACK_TRACE = 20_000;
    public static final int MAX_USER_AGENT = 300;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "status", nullable = false, updatable = false)
    private int status;

    @Column(name = "method", nullable = false, updatable = false, length = 10)
    private String method;

    @Column(name = "path", nullable = false, updatable = false, length = MAX_PATH)
    private String path;

    @Column(name = "exception_type", nullable = false, updatable = false, length = MAX_TYPE)
    private String exceptionType;

    @Column(name = "message", updatable = false, length = MAX_MESSAGE)
    private String message;

    @Column(name = "stack_trace", updatable = false, columnDefinition = "TEXT")
    private String stackTrace;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "ip_address", nullable = false, updatable = false, length = 45)
    private String ipAddress;

    @Column(name = "user_agent", updatable = false, length = MAX_USER_AGENT)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ServerError() {
    }

    public ServerError(int status, String method, String path, String exceptionType, String message, String stackTrace,
                       Long userId, String ipAddress, String userAgent) {
        this.status = status;
        this.method = method;
        this.path = path;
        this.exceptionType = exceptionType;
        this.message = message;
        this.stackTrace = stackTrace;
        this.userId = userId;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public int getStatus() { return status; }
    public String getMethod() { return method; }
    public String getPath() { return path; }
    public String getExceptionType() { return exceptionType; }
    public String getMessage() { return message; }
    public String getStackTrace() { return stackTrace; }
    public Long getUserId() { return userId; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public Instant getCreatedAt() { return createdAt; }
}
