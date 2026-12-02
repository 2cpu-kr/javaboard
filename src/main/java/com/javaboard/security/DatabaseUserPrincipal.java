package com.javaboard.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.io.Serial;
import java.util.Collection;

public final class DatabaseUserPrincipal extends User {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final Long adminUserId;

    DatabaseUserPrincipal(Long userId, Long adminUserId, String username, String passwordHash, boolean enabled,
                          Collection<? extends GrantedAuthority> authorities) {
        super(username, passwordHash, enabled, true, true, true, authorities);
        this.userId = userId;
        this.adminUserId = adminUserId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getAdminUserId() {
        return adminUserId;
    }
}
