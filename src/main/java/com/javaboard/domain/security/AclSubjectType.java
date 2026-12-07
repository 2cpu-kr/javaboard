package com.javaboard.domain.security;

/**
 * Values of {@code acl_policies.subject_type}: who a rule is about, with {@code subject_key} naming them.
 */
public enum AclSubjectType {
    /** One member; key: {@code users.id}. */
    USER,
    /** The members of an active member group; key: {@code user_groups.code} (codes never change). */
    GROUP,
    /**
     * Members of a level and above; key: the level ({@code 1} is everyone, visitors included, {@code 2} every member
     * who is not sanctioned).
     */
    LEVEL,
    /** One administrator, for admin menus; key: {@code admin_users.id}. */
    ADMIN;
}
