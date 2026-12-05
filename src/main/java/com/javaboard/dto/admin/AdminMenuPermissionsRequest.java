package com.javaboard.dto.admin;

import com.javaboard.security.menu.AdminMenuLevel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

/** An administrator's level on each admin menu, by menu key; a menu left out is NONE. */
public record AdminMenuPermissionsRequest(@NotNull @Size(max = 200) Map<String, @NotNull AdminMenuLevel> menus) {
}
