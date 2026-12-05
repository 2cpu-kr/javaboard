package com.javaboard.dto.admin;

import com.javaboard.security.menu.AdminMenuLevel;

import java.util.List;

/**
 * An administrator's level on every admin menu granted per administrator. {@code hiddenRules} counts their rules the
 * levels do not show (DENY, other priorities), which saving keeps.
 */
public record AdminMenuPermissionsView(Long adminUserId, String username, List<Menu> menus, int hiddenRules) {

    public record Menu(String key, String label, AdminMenuLevel level) {
    }
}
