package com.javaboard.security.menu;

import com.javaboard.domain.security.AclPermission;

import java.util.Collection;
import java.util.List;

/** How far an administrator may use an admin menu: not at all, view only, or view and change. */
public enum AdminMenuLevel {
    NONE(List.of()),
    READ(List.of(AclPermission.READ)),
    MANAGE(List.of(AclPermission.READ, AclPermission.MANAGE));

    private final List<AclPermission> permissions;

    AdminMenuLevel(List<AclPermission> permissions) {
        this.permissions = permissions;
    }

    /** The {@code ADMIN_MENU} rules this level is stored as. */
    public List<AclPermission> permissions() {
        return permissions;
    }

    /**
     * The level that the stored permissions amount to. Each request checks only its own permission, so MANAGE
     * without READ cannot open the menu and counts as NONE.
     */
    public static AdminMenuLevel of(Collection<AclPermission> granted) {
        if (!granted.contains(AclPermission.READ)) {
            return NONE;
        }
        return granted.contains(AclPermission.MANAGE) ? MANAGE : READ;
    }
}
