package com.javaboard.dto.admin;

import com.javaboard.security.menu.AdminMenuRegistry;

import java.util.List;
import java.util.function.Predicate;

/** One part of the admin sidebar: a group ({@code groupId} and {@code name} null = above every group) and its menus. */
public record AdminMenuSection(Long groupId, String name, List<AdminMenuRegistry.Menu> menus) {

    /** The same section with only the menus that pass. */
    public AdminMenuSection only(Predicate<AdminMenuRegistry.Menu> keep) {
        return new AdminMenuSection(groupId, name, menus.stream().filter(keep).toList());
    }
}
