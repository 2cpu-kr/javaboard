package com.javaboard.domain.security;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Values of {@code admin_users.admin_role}; every one grants access to the admin area. A Spring Security role is the
 * same name with the {@code ROLE_} prefix. {@link AdminRoles} repeats the names as constants for annotations.
 */
public enum AdminRole {
    ADMIN,
    SUPER_ADMIN;

    /** Every role that may use the admin area. */
    public static final Set<AdminRole> ALL = Set.of(values());

    /** The role names, e.g. for {@code hasAnyRole}. */
    public static List<String> names() {
        return Arrays.stream(values()).map(Enum::name).toList();
    }

    /** The Spring Security authority, e.g. {@code ROLE_ADMIN}. */
    public String authority() {
        return "ROLE_" + name();
    }
}
