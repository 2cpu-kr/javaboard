package com.javaboard.service.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.repository.settings.SiteSettingRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads admin list options from {@code site_settings}.
 * Reads the repository directly because {@link SiteSettingService} already depends on the audit service.
 */
@Component
public class AdminListSettings {

    public static final String PAGE_SIZE_KEY = "admin.page_size";
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 100;

    private final SiteSettingRepository repository;

    public AdminListSettings(SiteSettingRepository repository) {
        this.repository = repository;
    }

    /**
     * Rows per page for admin list screens. A missing or non-numeric value falls back to
     * {@value #DEFAULT_PAGE_SIZE}; values outside {@value #MIN_PAGE_SIZE}..{@value #MAX_PAGE_SIZE} are clamped.
     */
    @Transactional(readOnly = true)
    public int pageSize() {
        return repository.findById(PAGE_SIZE_KEY)
                .map(SiteSetting::getSettingValue)
                .map(AdminListSettings::parsePageSize)
                .orElse(DEFAULT_PAGE_SIZE);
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
