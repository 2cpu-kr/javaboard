package com.javaboard.service.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.repository.settings.SiteSettingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Reads admin list options from {@code site_settings}.
 * Reads the repository directly because {@link SiteSettingService} already depends on the audit service.
 * The page size is kept in memory for {@code javaboard.admin.page-size-cache-ttl} (default 60s), and dropped as soon
 * as a setting is saved through {@link SiteSettingService}; another server instance sees a change within the TTL.
 */
@Component
public class AdminListSettings {

    public static final String PAGE_SIZE_KEY = "admin.page_size";
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 100;

    private record Cached(int pageSize, Instant until) {
    }

    private final SiteSettingRepository repository;
    private final Duration cacheTtl;
    private volatile Cached cached;

    public AdminListSettings(SiteSettingRepository repository,
                             @Value("${javaboard.admin.page-size-cache-ttl:60s}") Duration cacheTtl) {
        this.repository = repository;
        this.cacheTtl = cacheTtl;
    }

    /**
     * Rows per page for admin list screens. A missing or non-numeric value falls back to
     * {@value #DEFAULT_PAGE_SIZE}; values outside {@value #MIN_PAGE_SIZE}..{@value #MAX_PAGE_SIZE} are clamped.
     */
    @Transactional(readOnly = true)
    public int pageSize() {
        var now = Instant.now();
        var current = cached;
        if (current != null && now.isBefore(current.until())) {
            return current.pageSize();
        }
        int pageSize = repository.findById(PAGE_SIZE_KEY)
                .map(SiteSetting::getSettingValue)
                .map(AdminListSettings::parsePageSize)
                .orElse(DEFAULT_PAGE_SIZE);
        if (!cacheTtl.isZero()) {
            cached = new Cached(pageSize, now.plus(cacheTtl));
        }
        return pageSize;
    }

    /** Drops the remembered value, so the next call reads the database again. */
    public void evict() {
        cached = null;
    }

    static int parsePageSize(String value) {
        try {
            long size = Long.parseLong(value == null ? "" : value.strip());
            return (int) Math.clamp(size, MIN_PAGE_SIZE, MAX_PAGE_SIZE);
        } catch (NumberFormatException exception) {
            return DEFAULT_PAGE_SIZE;
        }
    }
}
