package com.javaboard.db.migration;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.domain.security.AclEffect;
import com.javaboard.domain.security.AclPermission;
import com.javaboard.domain.security.AclSubjectType;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * V7 refuses acl_policies values the Java enums cannot read (and lets every enum value through, so a new constant
 * without a widening migration fails here), and drops the admin menu rules of administrators deleted before
 * deleting started to drop them.
 */
class V7AclValueChecksTest {

    private static final String INSERT = "INSERT INTO acl_policies (resource_type, resource_key, action, subject_type, "
            + "subject_key, effect, priority, created_at) VALUES ('ADMIN_MENU', ?, ?, ?, ?, ?, 100, TIMESTAMP '2026-01-01 00:00:00')";

    @Test
    void deletedAdministratorsLoseTheirRulesAndOnlyEnumValuesAreAccepted() {
        // One connection throughout: H2 evaluates a CHECK added by Flyway in Flyway's session, closed afterwards.
        var dataSource = new SingleConnectionDataSource(
                "jdbc:h2:mem:v7-check-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE", "sa", "", true);
        var jdbc = new JdbcTemplate(dataSource);
        var v5 = new V5__Seed_admin_menu_permissions(new StorageTimeZone("Asia/Seoul"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").javaMigrations(v5)
                .target("6").load().migrate();
        long active = admin(jdbc, "v7-active", "ACTIVE", true);
        long withdrawn = admin(jdbc, "v7-withdrawn", "WITHDRAWN", false);
        long inactive = admin(jdbc, "v7-inactive", "ACTIVE", false);
        for (long id : new long[]{active, withdrawn, inactive, 999_999}) {
            jdbc.update(INSERT, "settings", "READ", "ADMIN", String.valueOf(id), "ALLOW");
        }
        jdbc.update(INSERT, "settings", "READ", "USER", "1", "ALLOW");

        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").javaMigrations(v5).load().migrate();

        assertThat(jdbc.queryForList("SELECT subject_type || ':' || subject_key FROM acl_policies", String.class))
                .containsExactlyInAnyOrder("ADMIN:" + active, "USER:1");

        int key = 0;
        for (var subject : AclSubjectType.values()) {
            for (var action : AclPermission.values()) {
                for (var effect : AclEffect.values()) {
                    jdbc.update(INSERT, "enum-" + key++, action.name(), subject.name(), "k", effect.name());
                }
            }
        }
        assertThatThrownBy(() -> jdbc.update(INSERT, "bad-1", "READ", "ROLE", "k", "ALLOW"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(INSERT, "bad-2", "EXECUTE", "USER", "k", "ALLOW"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(INSERT, "bad-3", "READ", "USER", "k", "allow"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static long admin(JdbcTemplate jdbc, String username, String status, boolean active) {
        jdbc.update("INSERT INTO users (username, password_hash, status) VALUES (?, 'x', ?)", username, status);
        long user = jdbc.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, username);
        jdbc.update("INSERT INTO admin_users (user_id, admin_role, is_active) VALUES (?, 'ADMIN', ?)", user, active);
        return jdbc.queryForObject("SELECT id FROM admin_users WHERE user_id = ?", Long.class, user);
    }
}
