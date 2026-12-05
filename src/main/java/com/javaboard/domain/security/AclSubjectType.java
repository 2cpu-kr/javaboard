package com.javaboard.domain.security;

/**
 * Values of {@code acl_policies.subject_type}: who a rule is about, with {@code subject_key} naming them.
 */
public enum AclSubjectType {
    /** One member; key: {@code users.id}. */
    USER,
    /** The members of an active member group; key: {@code user_groups.code} (codes never change). */
    GROUP,
    /** Every signed-in member; key: {@code *}. */
    MEMBERS,
    /** Everyone, signed in or not; key: {@code *}. */
    EVERYONE,
    /** One administrator, for admin menus; key: {@code admin_users.id}. */
    ADMIN;

    /** The key of the subjects that stand for everyone of their kind ({@link #MEMBERS}, {@link #EVERYONE}). */
    public static final String ALL_KEY = "*";
}
