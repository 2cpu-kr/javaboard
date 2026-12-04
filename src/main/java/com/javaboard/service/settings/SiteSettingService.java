package com.javaboard.service.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.settings.SiteSettingResponse;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.audit.AdminAccessLogService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.ZoneId;
import java.util.List;

@Service
public class SiteSettingService {

    private final SiteSettingRepository repository;
    private final AdminAccessLogService auditService;
    private final AdminListSettings listSettings;
    private final ServiceTimeZone serviceTimeZone;
    private final SiteLanguage siteLanguage;

    public SiteSettingService(SiteSettingRepository repository, AdminAccessLogService auditService,
                              AdminListSettings listSettings, ServiceTimeZone serviceTimeZone,
                              SiteLanguage siteLanguage) {
        this.repository = repository;
        this.auditService = auditService;
        this.listSettings = listSettings;
        this.serviceTimeZone = serviceTimeZone;
        this.siteLanguage = siteLanguage;
    }

    @Transactional(readOnly = true)
    public List<SiteSettingResponse> findAll() {
        return repository.findAll(Sort.by("settingKey")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }

    @Transactional
    public SiteSettingResponse updateSetting(SiteSettingUpdateRequest request) {
        String value = normalizedValue(request.settingKey(), request.settingValue());
        SiteSetting setting = repository.findById(request.settingKey()).orElseGet(() ->
                new SiteSetting(request.settingKey(), value, request.valueType(), request.description()));
        setting.setSettingValue(value);
        setting.setValueType(request.valueType());
        if (request.description() != null) {
            setting.setDescription(request.description());
        }
        SiteSetting saved = repository.saveAndFlush(setting);
        auditService.recordSiteSettingUpdate(saved.getSettingKey());
        if (AdminListSettings.PAGE_SIZE_KEY.equals(saved.getSettingKey())) {
            evictAfterCommit(listSettings::evict);
        } else if (ServiceTimeZone.KEY.equals(saved.getSettingKey())) {
            evictAfterCommit(serviceTimeZone::evict);
        } else if (SiteLanguage.KEY.equals(saved.getSettingKey())) {
            evictAfterCommit(siteLanguage::evict);
        }
        return toResponse(saved);
    }

    /**
     * The value to store: the service time zone and the page language must be valid and are stored in their normal
     * form; other settings are stored as given.
     */
    private static String normalizedValue(String key, String value) {
        if (ServiceTimeZone.KEY.equals(key)) {
            return ServiceTimeZone.parse(value).map(ZoneId::getId).orElseThrow(() ->
                    new BusinessException(HttpStatus.BAD_REQUEST, "올바른 시간대가 아닙니다. 예: Asia/Seoul, UTC"));
        }
        if (SiteLanguage.KEY.equals(key)) {
            return SiteLanguage.parse(value).orElseThrow(() ->
                    new BusinessException(HttpStatus.BAD_REQUEST, "올바른 언어 태그가 아닙니다. 예: ko, en, en-US"));
        }
        return value;
    }

    /** After commit, so a parallel request cannot cache the old value again in between. */
    private static void evictAfterCommit(Runnable evict) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evict.run();
            }
        });
    }

    private SiteSettingResponse toResponse(SiteSetting setting) {
        return new SiteSettingResponse(setting.getSettingKey(), setting.getSettingValue(),
                setting.getValueType(), setting.getDescription(), setting.getUpdatedAt());
    }
}
