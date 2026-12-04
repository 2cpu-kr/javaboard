package com.javaboard.domain.security;

/**
 * {@link AdminRole} names as compile-time constants, for {@code @PreAuthorize} expressions and other annotations
 * (an enum's name cannot be used there). Kept equal to the enum by {@code AdminRolesTest}.
 */
public final class AdminRoles {

    public static final String ADMIN = "ADMIN";
    public static final String SUPER_ADMIN = "SUPER_ADMIN";

    /** {@code @PreAuthorize} expression: any administrator. */
    public static final String HAS_ADMIN_ROLE = "hasAnyRole('" + ADMIN + "', '" + SUPER_ADMIN + "')";
    /** {@code @PreAuthorize} expression: a super administrator only. */
    public static final String HAS_SUPER_ADMIN_ROLE = "hasRole('" + SUPER_ADMIN + "')";

    private AdminRoles() {
    }
}
