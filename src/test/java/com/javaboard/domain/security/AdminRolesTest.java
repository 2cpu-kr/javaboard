package com.javaboard.domain.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** The annotation constants must name the enum's roles exactly. */
class AdminRolesTest {

    @Test
    void constantsMatchTheEnum() {
        assertThat(AdminRoles.ADMIN).isEqualTo(AdminRole.ADMIN.name());
        assertThat(AdminRoles.SUPER_ADMIN).isEqualTo(AdminRole.SUPER_ADMIN.name());
        assertThat(AdminRole.names()).containsExactly(AdminRoles.ADMIN, AdminRoles.SUPER_ADMIN);
        assertThat(AdminRoles.HAS_ADMIN_ROLE).contains(AdminRole.names().stream().map(name -> "'" + name + "'").toList());
        assertThat(AdminRole.SUPER_ADMIN.authority()).isEqualTo("ROLE_SUPER_ADMIN");
    }
}
