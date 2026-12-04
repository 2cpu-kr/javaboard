package com.javaboard.dto.member;

/**
 * What the member's page shows about the signed-in member.
 *
 * @param hasPassword          false for an account made through SNS sign-up until the member sets a password
 * @param usernameChangeable   whether the username was generated at SNS sign-up and may still be changed (once)
 */
public record MemberProfileView(String username, String nickname, String email, String joinedAt, boolean hasPassword,
                                boolean usernameChangeable) {
}
