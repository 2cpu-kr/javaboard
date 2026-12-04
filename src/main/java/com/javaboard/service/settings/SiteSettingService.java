package com.javaboard.service.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.settings.SiteSettingResponse;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.audit.AdminAccessLogService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

@Service
public class SiteSettingService {

    private final SiteSettingRepository repository;
    private final AdminAccessLogService auditService;
    private final AdminListSettings listSettings;

    public SiteSettingService(SiteSettingRepository repository, AdminAccessLogService auditService,
                              AdminListSettings listSettings) {
        this.repository = repository;
        this.auditService = auditService;
        this.listSettings = listSettings;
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
        SiteSetting setting = repository.findById(request.settingKey()).orElseGet(() ->
                new SiteSetting(request.settingKey(), request.settingValue(), request.valueType(), request.description()));
        setting.setSettingValue(request.settingValue());
        setting.setValueType(request.valueType());
        if (request.description() != null) {
            setting.setDescription(request.description());
        }
        SiteSetting saved = repository.saveAndFlush(setting);
        auditService.recordSiteSettingUpdate(saved.getSettingKey());
        if (AdminListSettings.PAGE_SIZE_KEY.equals(saved.getSettingKey())) {
            // After commit, so a parallel request cannot cache the old value again in between.
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    listSettings.evict();
                }
            });
        }
        return toResponse(saved);
    }

    private SiteSettingResponse toResponse(SiteSetting setting) {
        return new SiteSettingResponse(setting.getSettingKey(), setting.getSettingValue(),
                setting.getValueType(), setting.getDescription(), setting.getUpdatedAt());
    }
}
