package com.javaboard.domain.member;

/** Values stored in {@code users.status} for members. Admins can switch a member between ACTIVE and BLOCKED. */
public enum MemberStatus {
    ACTIVE,
    BLOCKED,
    WITHDRAWN
}
