package com.javaboard.config;

import com.javaboard.service.settings.ServiceTimeZone;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.util.Map;
import java.util.TimeZone;

/**
 * The time zone in which timestamps are written to and read from the database's {@code TIMESTAMP} columns
 * ({@code javaboard.storage.time-zone}, environment variable {@code JAVABOARD_STORAGE_TIME_ZONE}, default
 * {@code Asia/Seoul}), independent of the server's own time zone. The columns hold wall-clock times without an
 * offset, so this zone decides what those times mean.
 * <p>
 * Hibernate binds {@code Instant} fields as plain timestamps converted to this zone
 * ({@code hibernate.type.preferred_instant_jdbc_type=TIMESTAMP} with {@code hibernate.jdbc.time_zone}); without that,
 * the stored wall time would follow the JVM (and database session) time zone. Changing the zone of a database that
 * already has rows needs those rows converted, since existing values are not rewritten.
 * <p>
 * An invalid zone fails startup: Hibernate would otherwise fall back to GMT without a word.
 */
@Component
public class StorageTimeZone implements HibernatePropertiesCustomizer {

    public static final String PROPERTY = "javaboard.storage.time-zone";
    public static final ZoneId DEFAULT = ZoneId.of("Asia/Seoul");

    private final ZoneId zone;

    public StorageTimeZone(@Value("${" + PROPERTY + ":Asia/Seoul}") String zone) {
        this.zone = ServiceTimeZone.parse(zone).orElseThrow(() -> new IllegalStateException(
                PROPERTY + " (JAVABOARD_STORAGE_TIME_ZONE) is not a valid time zone ID: '" + zone
                        + "'. Use a region such as Asia/Seoul, UTC or an offset such as +09:00."));
    }

    public ZoneId zone() {
        return zone;
    }

    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties.put("hibernate.type.preferred_instant_jdbc_type", "TIMESTAMP");
        hibernateProperties.put("hibernate.jdbc.time_zone", TimeZone.getTimeZone(zone));
    }
}
