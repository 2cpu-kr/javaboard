package com.javaboard.support;

import com.javaboard.domain.member.User;
import com.javaboard.repository.member.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that timestamps land in the database as wall-clock times of the storage time zone, not the JVM's, and read
 * back as the same instant. Shared by the H2 and the PostgreSQL tests.
 */
public final class StoredTimeCheck {

    private StoredTimeCheck() {
    }

    public static void storesWallTimeIn(ZoneId zone, UserRepository users, JdbcTemplate jdbcTemplate, String username) {
        // The same wall time in both zones would prove nothing.
        var at = Instant.parse("2026-01-15T03:04:05Z");
        assertThat(at.atZone(zone).toLocalDateTime()).as("pick a storage zone other than the JVM's")
                .isNotEqualTo(at.atZone(ZoneId.systemDefault()).toLocalDateTime());

        var user = new User(username, "not-a-real-hash");
        user.setLockedUntil(at);
        var id = users.save(user).getId();
        try {
            var raw = jdbcTemplate.queryForObject("select locked_until from users where id = ?", LocalDateTime.class, id);
            assertThat(raw).isEqualTo(at.atZone(zone).toLocalDateTime());

            // Times set by the entity itself (@PrePersist) follow the same zone.
            var created = jdbcTemplate.queryForObject("select created_at from users where id = ?", LocalDateTime.class, id);
            var nowInZone = LocalDateTime.now(zone);
            assertThat(created).isBetween(nowInZone.minusMinutes(5), nowInZone.plusMinutes(1));

            assertThat(users.findById(id).orElseThrow().getLockedUntil()).isEqualTo(at);
        } finally {
            users.deleteById(id);
        }
    }
}
