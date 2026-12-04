package com.javaboard.dto.member;

/** What the member's page shows about the signed-in member. */
public record MemberProfileView(String username, String nickname, String email, String joinedAt) {
}
