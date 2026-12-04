package com.javaboard.config;

import com.javaboard.support.SourceRules.Rule;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static com.javaboard.support.SourceRules.matches;
import static com.javaboard.support.SourceRules.violations;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The server may run in another time zone than the service (a server in the US for a service in Korea), so times must
 * never depend on the server's zone. Stored times follow {@link StorageTimeZone} ({@code JAVABOARD_STORAGE_TIME_ZONE}),
 * shown times the service time zone ({@code DisplayTime}). This scans the application code for calls that take the
 * JVM's default zone. Use {@code Instant.now()} for points in time and {@code LocalDate.now(storageTimeZone.zone())}
 * (or another explicit zone) for dates.
 */
class ServerTimeZoneUsageTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");

    private static final List<Rule> RULES = List.of(
            new Rule("local date/time from the server zone (pass the storage or service zone)",
                    "\\b(?:LocalDate|LocalDateTime|LocalTime|ZonedDateTime|OffsetDateTime|OffsetTime|Year|YearMonth|MonthDay)\\.now\\(\\s*\\)"),
            new Rule("server default zone", "ZoneId\\.systemDefault\\(|TimeZone\\.getDefault\\(|Clock\\.systemDefaultZone\\("),
            new Rule("legacy date in the server zone", "new\\s+(?:java\\.util\\.)?Date\\(\\s*\\)|Calendar\\.getInstance\\(\\s*\\)|new\\s+GregorianCalendar\\("),
            new Rule("database clock in the DB session zone (set the time in Java)",
                    "\\bCURRENT_(?:TIMESTAMP|DATE|TIME)\\b|\\bLOCALTIMESTAMP\\b"));

    @Test
    void applicationCodeNeverUsesTheServerTimeZone() throws IOException {
        assertThat(violations(MAIN_JAVA, ".java", RULES)).isEmpty();
    }

    @Test
    void theRulesCatchWhatTheyDescribe() {
        assertThat(matches(RULES, "var today = LocalDate.now();")).isTrue();
        assertThat(matches(RULES, "var at = LocalDateTime.now( );")).isTrue();
        assertThat(matches(RULES, "ZoneId zone = ZoneId.systemDefault();")).isTrue();
        assertThat(matches(RULES, "var created = new Date();")).isTrue();
        assertThat(matches(RULES, "var calendar = Calendar.getInstance();")).isTrue();
        assertThat(matches(RULES, "@Query(\"select l from VisitLog l where l.createdAt < current_timestamp\")")).isTrue();

        assertThat(matches(RULES, "Instant now = Instant.now();")).isFalse();
        assertThat(matches(RULES, "audit(\"login\", Instant.now(), \"ok\");")).isFalse();
        assertThat(matches(RULES, "var today = LocalDate.now(storageTimeZone.zone());")).isFalse();
        assertThat(matches(RULES, "var at = LocalDateTime.ofInstant(instant, zone);")).isFalse();
    }
}
