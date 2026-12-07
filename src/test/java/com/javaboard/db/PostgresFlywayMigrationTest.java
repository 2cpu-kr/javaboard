package com.javaboard.db;

import com.javaboard.repository.member.UserRepository;
import com.javaboard.support.SessionStoreCheck;
import com.javaboard.support.StoredTimeCheck;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the Flyway migrations on a real PostgreSQL and has Hibernate validate the entities against the result,
 * complementing {@link FlywayMigrationTest} (H2 in PostgreSQL mode). Opt-in, because the regular test run must
 * not need a database server: set {@code JAVABOARD_PG_TEST_URL} (plus {@code JAVABOARD_PG_TEST_USERNAME} and
 * {@code JAVABOARD_PG_TEST_PASSWORD}) to a database where the user may create schemas. Everything happens in a
 * throwaway schema with a random name that is dropped afterwards, so existing tables are not touched.
 * A schema left behind by an interrupted run is named {@code javaboard_migration_test_*} and can be dropped by hand.
 */
@EnabledIfEnvironmentVariable(named = "JAVABOARD_PG_TEST_URL", matches = ".+")
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.flyway.create-schemas=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        // A zone far from the JVM's, so the stored-time check sees whether the storage zone is applied.
        "javaboard.storage.time-zone=Pacific/Kiritimati"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PostgresFlywayMigrationTest {

    /** A new schema per run, so an interrupted earlier run or a parallel one can never be mistaken for this one. */
    static final String SCHEMA = "javaboard_migration_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcIndexedSessionRepository sessions;

    @Autowired
    private UserRepository users;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        String url = System.getenv("JAVABOARD_PG_TEST_URL");
        registry.add("spring.datasource.url", () -> url + (url.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA);
        registry.add("spring.datasource.username", () -> System.getenv("JAVABOARD_PG_TEST_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("JAVABOARD_PG_TEST_PASSWORD", ""));
        registry.add("spring.flyway.default-schema", () -> SCHEMA);
        registry.add("spring.flyway.schemas", () -> SCHEMA);
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }

    @AfterAll
    void dropSchema() {
        jdbcTemplate.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
    }

    @Test
    void timestampsAreStoredAsWallTimeOfTheStorageTimeZone() {
        StoredTimeCheck.storesWallTimeIn(ZoneId.of("Pacific/Kiritimati"), users, jdbcTemplate, "pg-storage-zone-user");
    }

    @Test
    void theSessionStoreWorksOnTheMigratedSessionTables() {
        SessionStoreCheck.saveFindExpireAndDelete(sessions);
    }

    @Test
    void migrationsApplyOnPostgresqlAndMatchTheEntities() {
        assertThat(jdbcTemplate.queryForObject("select current_schema()", String.class)).isEqualTo(SCHEMA);
        var versions = jdbcTemplate.queryForList(
                "select version from flyway_schema_history where success and version is not null order by installed_rank", String.class);
        // Every migration on the classpath applied and none failed; later versions need no change here.
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).allMatch(migration -> migration.getState().isApplied() && !migration.getState().isFailed());
        assertThat(versions).containsSubsequence("1", "2");

        var column = jdbcTemplate.queryForMap("""
                select data_type, character_maximum_length, is_nullable from information_schema.columns
                where table_schema = ? and table_name = 'users' and column_name = 'last_login_ip'
                """, SCHEMA);
        assertThat(column.get("data_type")).isEqualTo("character varying");
        assertThat(((Number) column.get("character_maximum_length")).intValue()).isEqualTo(45);
        assertThat(column.get("is_nullable")).isEqualTo("YES");

        var aclIndexes = jdbcTemplate.queryForList(
                "select indexname from pg_indexes where schemaname = ? and tablename = 'acl_policies'", String.class, SCHEMA);
        assertThat(aclIndexes).as("V6").contains("idx_acl_subject").doesNotContain("idx_acl_lookup");
        assertThat(jdbcTemplate.queryForList("select conname from pg_constraint c join pg_namespace n on n.oid = c.connamespace "
                + "where n.nspname = ? and conname like 'ck_acl_%'", String.class, SCHEMA))
                .as("V7").containsExactlyInAnyOrder("ck_acl_subject_type", "ck_acl_action", "ck_acl_effect");
        assertThat(jdbcTemplate.queryForObject("select pg_get_constraintdef(c.oid) from pg_constraint c join pg_namespace n "
                + "on n.oid = c.connamespace where n.nspname = ? and conname = 'ck_acl_action'", String.class, SCHEMA))
                .as("V8 allows REPLY and COMMENT").contains("REPLY", "COMMENT");
        assertThat(jdbcTemplate.queryForList("select table_name from information_schema.tables where table_schema = ? "
                + "and table_name like 'board%' and table_name not like '%audit_logs'", String.class, SCHEMA)).as("V8, V17").containsExactlyInAnyOrder("board_groups", "boards", "board_reports");
        assertThat(jdbcTemplate.queryForList("select table_name from information_schema.tables where table_schema = ? "
                + "and table_name like 'poll%'", String.class, SCHEMA)).as("V20")
                .containsExactlyInAnyOrder("polls", "poll_options", "poll_votes", "poll_vote_options");
        assertThat(jdbcTemplate.queryForList("select conname from pg_constraint c join pg_namespace n on n.oid = c.connamespace "
                + "where n.nspname = ? and conname = 'uk_user_agent_daily_stats'", String.class, SCHEMA)).as("V21").hasSize(1);
        assertThat(jdbcTemplate.queryForList("select conname from pg_constraint c join pg_namespace n on n.oid = c.connamespace "
                + "where n.nspname = ? and conname in ('ck_boards_attachment_position', 'ck_boards_attachment_limits', "
                + "'uk_article_attachments_stored', 'ck_article_attachments_image', 'ck_attachment_downloads_type', "
                + "'fk_attachment_downloads_user')", String.class, SCHEMA)).as("V22").hasSize(6);
        assertThat(jdbcTemplate.queryForList("select conname from pg_constraint c join pg_namespace n on n.oid = c.connamespace "
                + "where n.nspname = ? and conname in ('ck_boards_content_editor', 'ck_boards_editor_image_size', "
                + "'ck_articles_content_format', 'fk_editor_images_board', 'fk_editor_images_article', "
                + "'fk_editor_images_uploader', 'uk_editor_images_stored', 'ck_editor_images_type')", String.class, SCHEMA))
                .as("V23").hasSize(8);
        assertThat(jdbcTemplate.queryForList("select conname from pg_constraint c join pg_namespace n on n.oid = c.connamespace "
                + "where n.nspname = ? and conname = 'ck_boards_new_mark_hours'", String.class, SCHEMA)).as("V24").hasSize(1);
        assertThat(jdbcTemplate.queryForList("select indexname from pg_indexes where schemaname = ? and tablename = 'articles'",
                String.class, SCHEMA)).as("V9").contains("idx_articles_list", "idx_articles_notice", "idx_articles_author",
                "idx_articles_recent");
        assertThat(jdbcTemplate.queryForList("select indexname from pg_indexes where schemaname = ? "
                + "and tablename = 'article_comments'", String.class, SCHEMA)).as("V10")
                .contains("idx_article_comments_article", "idx_article_comments_parent", "idx_article_comments_author");
        assertThat(jdbcTemplate.queryForList("select indexname from pg_indexes where schemaname = ? "
                + "and tablename like '%audit_logs'", String.class, SCHEMA)).as("V11")
                .contains("idx_admin_audit_logs_user", "idx_admin_audit_logs_created", "idx_member_audit_logs_user",
                        "idx_board_audit_logs_board", "idx_security_audit_logs_success")
                // The primary key keeps PostgreSQL's generated name admin_access_logs_pkey (the name differs per database).
                .doesNotContain("idx_admin_access_logs_user_created", "idx_admin_access_logs_created");
        assertThat(jdbcTemplate.queryForList("select table_name from information_schema.tables where table_schema = ? "
                + "and table_name like '%_logs'", String.class, SCHEMA)).as("V11").contains("admin_audit_logs",
                "member_audit_logs", "board_audit_logs", "security_audit_logs").doesNotContain("admin_access_logs");
        assertThat(jdbcTemplate.queryForList("select indexname from pg_indexes where schemaname = ? "
                + "and tablename like 'banner%'", String.class, SCHEMA)).as("V12")
                .contains("uq_banner_groups_code", "idx_banner_groups_slot", "idx_banners_group", "pk_banner_daily_stats",
                        "idx_banner_daily_stats_date");
        assertThat(jdbcTemplate.queryForList("select constraint_name from information_schema.table_constraints "
                + "where table_schema = ? and table_name like 'banner%' and constraint_type in ('CHECK', 'FOREIGN KEY')",
                String.class, SCHEMA)).as("V12").contains("ck_banners_type", "ck_banners_device", "fk_banners_group",
                "fk_banner_daily_stats_banner");
        assertThat(jdbcTemplate.queryForList("select indexname from pg_indexes where schemaname = ? "
                + "and tablename like 'message%'", String.class, SCHEMA)).as("V13")
                .contains("idx_messages_receiver", "idx_messages_sender", "pk_message_blocks", "idx_message_blocks_blocked");
        assertThat(jdbcTemplate.queryForList("select constraint_name from information_schema.table_constraints "
                + "where table_schema = ? and table_name like 'message%' and constraint_type in ('CHECK', 'FOREIGN KEY')",
                String.class, SCHEMA)).as("V13").contains("fk_messages_sender", "fk_messages_receiver",
                "fk_message_blocks_blocker", "fk_message_blocks_blocked", "ck_message_blocks_not_self");
        assertThat(jdbcTemplate.queryForList("select indexname from pg_indexes where schemaname = ? "
                + "and tablename = 'current_visitors'", String.class, SCHEMA)).as("V14")
                .contains("pk_current_visitors", "idx_current_visitors_last_seen");
    }
}
