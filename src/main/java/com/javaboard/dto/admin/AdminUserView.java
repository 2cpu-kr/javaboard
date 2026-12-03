package com.javaboard.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One admin account in the admin user list.
 *
 * @param id        {@code admin_users.id}, used by the delete API
 * @param protectedAccount true for SUPER_ADMIN accounts, which cannot be deleted
 * @param createdAt creation time formatted as {@code yyyy-MM-dd HH:mm:ss} in the server time zone
 */
@Schema(description = "관리자 계정")
public record AdminUserView(Long id, String username, String email, String role, boolean active,
                            boolean protectedAccount, String createdAt) {
}
