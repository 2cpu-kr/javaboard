package com.javaboard.config;

import com.javaboard.repository.member.UserRepository;
import com.javaboard.support.StoredTimeCheck;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorageTimeZoneTest {

    @Test
    void acceptsRegionsAndOffsetsAndSetsHibernateToStorePlainTimestampsInTheZone() {
        assertThat(new StorageTimeZone("UTC").zone()).isEqualTo(ZoneId.of("UTC"));
        assertThat(new StorageTimeZone(" +09:00 ").zone()).isEqualTo(ZoneId.of("+09:00"));

        var properties = new HashMap<String, Object>();
        new StorageTimeZone("America/New_York").customize(properties);
        assertThat(properties).containsEntry("hibernate.type.preferred_instant_jdbc_type", "TIMESTAMP")
                .containsEntry("hibernate.jdbc.time_zone", TimeZone.getTimeZone("America/New_York"));
    }

    @Test
    void rejectsInvalidZonesInsteadOfFallingBackToGmt() {
        for (var invalid : new String[] {"KST", "Asia/Nowhere", "", " "}) {
            assertThatThrownBy(() -> new StorageTimeZone(invalid))
                    .as(invalid)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("JAVABOARD_STORAGE_TIME_ZONE");
        }
    }

    @Nested
    @SpringBootTest
    class Default {

        @Autowired
        private StorageTimeZone storageTimeZone;

        @Test
        void isAsiaSeoulWhichMatchesTheRowsWrittenSoFar() {
            assertThat(storageTimeZone.zone()).isEqualTo(StorageTimeZone.DEFAULT).isEqualTo(ZoneId.of("Asia/Seoul"));
        }
    }

    /** A zone far from the JVM's (UTC+14, no daylight saving), so a wrong zone shows up in the stored value. */
    @Nested
    @SpringBootTest(properties = "javaboard.storage.time-zone=Pacific/Kiritimati")
    class Configured {

        @Autowired
        private UserRepository users;

        @Autowired
        private JdbcTemplate jdbcTemplate;

        @Test
        void timestampsAreStoredAsWallTimeOfTheConfiguredZone() {
            StoredTimeCheck.storesWallTimeIn(ZoneId.of("Pacific/Kiritimati"), users, jdbcTemplate, "storage-zone-user");
        }
    }
}
