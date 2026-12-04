package com.javaboard.domain.security;

import java.util.List;

/**
 * Values of {@code admin_users.admin_role} that grant access to the admin area, and the matching
 * {@code @PreAuthorize} expressions. A Spring Security role is the same name with the {@code ROLE_} prefix.
 */
public final class AdminRoles {

    public static final String ADMIN = "ADMIN";
    public static final String SUPER_ADMIN = "SUPER_ADMIN";
    /** Every role that may use the admin area. */
    public static final List<String> ALL = List.of(ADMIN, SUPER_ADMIN);

    /** {@code @PreAuthorize} expression: any administrator. */
    public static final String HAS_ADMIN_ROLE = "hasAnyRole('" + ADMIN + "', '" + SUPER_ADMIN + "')";
    /** {@code @PreAuthorize} expression: a super administrator only. */
    public static final String HAS_SUPER_ADMIN_ROLE = "hasRole('" + SUPER_ADMIN + "')";

    private AdminRoles() {
    }
}
