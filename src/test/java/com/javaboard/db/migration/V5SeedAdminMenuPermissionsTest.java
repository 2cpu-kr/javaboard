package com.javaboard.db.migration;

import com.javaboard.config.StorageTimeZone;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * V5 keeps what the administrators of the time could do once admin menus are permission-checked: each ADMIN gets
 * view and change on every menu, super administrators get no rows (they always have everything), and the rows are
 * stamped with the wall-clock time of the storage time zone.
 */
class V5SeedAdminMenuPermissionsTest {

    private static final ZoneId STORAGE_ZONE = ZoneId.of("Pacific/Kiritimati");

    @Test
    void existingAdministratorsKeepEveryMenuOfTheTime() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:v5-seed-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(dataSource);
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("4").load().migrate();
        long admin = account(jdbc, "seed-admin", "ADMIN");
        account(jdbc, "seed-super", "SUPER_ADMIN");

        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration")
                .javaMigrations(new V5__Seed_admin_menu_permissions(new StorageTimeZone(STORAGE_ZONE.getId())))
                .target("5").load().migrate();

        var rules = jdbc.queryForList("SELECT resource_key || ':' || action FROM acl_policies WHERE resource_type = "
                + "'ADMIN_MENU' AND subject_type = 'ADMIN' AND subject_key = ? AND effect = 'ALLOW'", String.class,
                String.valueOf(admin));
        assertThat(rules).hasSize(V5__Seed_admin_menu_permissions.MENUS.size() * 2)
                .contains("members:READ", "members:MANAGE", "settings:MANAGE", "audit-logs:READ");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM acl_policies", Long.class)).isEqualTo(rules.size());
        var stamped = jdbc.queryForObject("SELECT max(created_at) FROM acl_policies", Timestamp.class).toLocalDateTime();
        assertThat(Duration.between(stamped, LocalDateTime.ofInstant(Instant.now(), STORAGE_ZONE)).abs())
                .isLessThan(Duration.ofMinutes(5));
    }

    private static long account(JdbcTemplate jdbc, String username, String role) {
        jdbc.update("INSERT INTO users (username, password_hash) VALUES (?, 'x')", username);
        long user = jdbc.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, username);
        jdbc.update("INSERT INTO admin_users (user_id, admin_role) VALUES (?, ?)", user, role);
        return jdbc.queryForObject("SELECT id FROM admin_users WHERE user_id = ?", Long.class, user);
    }
}
