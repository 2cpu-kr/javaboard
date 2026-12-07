package com.javaboard.db.migration;

import com.javaboard.config.StorageTimeZone;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * V32 puts every member at level 2 (and new rows too), turns the "everyone"/"all members" rules into LEVEL 1 and
 * LEVEL 2, and gives every board READ rule a LIST twin so lists stay as open as reading was.
 */
class V32MemberLevelsTest {

    private static final String RULE = "INSERT INTO acl_policies (resource_type, resource_key, action, subject_type, "
            + "subject_key, effect, priority, created_at) VALUES (?, ?, ?, ?, ?, 'ALLOW', 100, TIMESTAMP '2026-01-01 00:00:00')";

    @Test
    void membersStartAtLevelTwoAndEveryoneRulesBecomeLevelRules() {
        var dataSource = new SingleConnectionDataSource(
                "jdbc:h2:mem:v32-level-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE", "sa", "", true);
        var jdbc = new JdbcTemplate(dataSource);
        var v5 = new V5__Seed_admin_menu_permissions(new StorageTimeZone("Asia/Seoul"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").javaMigrations(v5)
                .target("31").load().migrate();
        jdbc.update("INSERT INTO users (username, password_hash, member_level) VALUES ('v32-a', 'x', 1)");
        jdbc.update("INSERT INTO users (username, password_hash, member_level) VALUES ('v32-b', 'x', 7)");
        jdbc.update(RULE, "BOARD_GROUP", "1", "READ", "EVERYONE", "*");
        jdbc.update(RULE, "BOARD_GROUP", "1", "WRITE", "MEMBERS", "*");
        jdbc.update(RULE, "BOARD", "2", "READ", "GROUP", "vip");
        jdbc.update(RULE, "BOARD", "2", "DOWNLOAD", "EVERYONE", "*");

        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").javaMigrations(v5).load().migrate();

        assertThat(jdbc.queryForList("SELECT DISTINCT member_level FROM users WHERE username LIKE 'v32-%'", Integer.class))
                .containsExactly(2);
        jdbc.update("INSERT INTO users (username, password_hash) VALUES ('v32-new', 'x')");
        assertThat(jdbc.queryForObject("SELECT member_level FROM users WHERE username = 'v32-new'", Integer.class))
                .isEqualTo(2);
        assertThat(jdbc.queryForList("SELECT resource_type || ':' || resource_key || ':' || action || ':' || subject_type "
                        + "|| ':' || subject_key FROM acl_policies WHERE resource_type IN ('BOARD_GROUP', 'BOARD')", String.class))
                .containsExactlyInAnyOrder("BOARD_GROUP:1:READ:LEVEL:1", "BOARD_GROUP:1:LIST:LEVEL:1",
                        "BOARD_GROUP:1:WRITE:LEVEL:2", "BOARD:2:READ:GROUP:vip", "BOARD:2:LIST:GROUP:vip",
                        "BOARD:2:DOWNLOAD:LEVEL:1");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM member_levels", Integer.class)).isZero();
        assertThatThrownBy(() -> jdbc.update("UPDATE users SET member_level = 0 WHERE username = 'v32-new'"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(RULE, "BOARD", "3", "READ", "EVERYONE", "*"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
