package com.javaboard.dto.audit;

/**
 * One row of the admin audit log screen.
 *
 * @param username      acting account, or {@code null} for failures, which never record an account
 * @param failureReason reason code for a failed attempt (e.g. BAD_CREDENTIALS), otherwise {@code null}
 * @param createdAt     creation time formatted as {@code yyyy-MM-dd HH:mm:ss} in the service time zone
 */
public record AdminAccessLogView(Long id, String username, String action, String path, String ipAddress,
                                 boolean success, String failureReason, String createdAt) {
}
