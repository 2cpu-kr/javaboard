package com.javaboard.repository.member;

/**
 * What a signed-in session needs to know about its ACTIVE user on each request, read in one query.
 *
 * @param passwordHash       the current password hash, {@code ""} while the account has none (SNS sign-up)
 * @param activeAdminUserId  the user's active ADMIN or SUPER_ADMIN {@code admin_users.id}, or {@code null}
 */
public record SessionAccount(String passwordHash, Long activeAdminUserId) {
}
