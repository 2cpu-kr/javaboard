package com.javaboard.service.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.settings.SiteSettingResponse;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.audit.AdminAccessLogService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SiteSettingService {

    private final SiteSettingRepository repository;
    private final AdminAccessLogService auditService;

    public SiteSettingService(SiteSettingRepository repository, AdminAccessLogService auditService) {
        this.repository = repository;
        this.auditService = auditService;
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
        return toResponse(saved);
    }

    private SiteSettingResponse toResponse(SiteSetting setting) {
        return new SiteSettingResponse(setting.getSettingKey(), setting.getSettingValue(),
                setting.getValueType(), setting.getDescription(), setting.getUpdatedAt());
    }
}
