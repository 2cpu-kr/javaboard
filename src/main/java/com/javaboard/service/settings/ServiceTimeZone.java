package com.javaboard.service.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.repository.settings.SiteSettingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

/**
 * The service's time zone ({@code site_settings.site.time_zone}), in which times are shown to people. It is separate
 * from the server's own time zone, so the service can run on a server set to UTC (or anything else).
 * Kept in memory for {@code javaboard.site.time-zone-cache-ttl} (default 60s) and dropped as soon as the setting is
 * saved through {@link SiteSettingService}; another server instance sees a change within the TTL.
 */
@Component
public class ServiceTimeZone {

    public static final String KEY = "site.time_zone";
    public static final ZoneId DEFAULT = ZoneId.of("Asia/Seoul");

    private record Cached(ZoneId zone, Instant until) {
    }

    private final SiteSettingRepository repository;
    private final Duration cacheTtl;
    private volatile Cached cached;

    public ServiceTimeZone(SiteSettingRepository repository,
                           @Value("${javaboard.site.time-zone-cache-ttl:60s}") Duration cacheTtl) {
        this.repository = repository;
        this.cacheTtl = cacheTtl;
    }

    /** The configured zone; {@link #DEFAULT} when the setting is missing or not a valid zone ID. */
    @Transactional(readOnly = true)
    public ZoneId zone() {
        var now = Instant.now();
        var current = cached;
        if (current != null && now.isBefore(current.until())) {
            return current.zone();
        }
        var zone = repository.findById(KEY).map(SiteSetting::getSettingValue).flatMap(ServiceTimeZone::parse).orElse(DEFAULT);
        if (!cacheTtl.isZero()) {
            cached = new Cached(zone, now.plus(cacheTtl));
        }
        return zone;
    }

    /** Drops the remembered value, so the next call reads the database again. */
    public void evict() {
        cached = null;
    }

    /**
     * A zone ID such as {@code Asia/Seoul}, {@code UTC} or {@code +09:00}. Three-letter abbreviations like {@code KST}
     * are not accepted: most are ambiguous.
     */
    public static Optional<ZoneId> parse(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(ZoneId.of(value.strip()));
        } catch (DateTimeException invalid) {
            return Optional.empty();
        }
    }
}
