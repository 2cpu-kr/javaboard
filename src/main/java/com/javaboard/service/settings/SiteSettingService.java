package com.javaboard.service.settings;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.settings.SiteSettingResponse;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.audit.AuditRecorder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reads and saves site settings. Settings listed in {@link SiteSettingRegistry} are checked and stored in their
 * standard form with their defined value type; other keys are stored as given. Each save publishes a
 * {@link SiteSettingChangedEvent}, so the beans that cache a setting drop it after commit.
 */
@Service
public class SiteSettingService {

    private final SiteSettingRepository repository;
    private final AuditRecorder auditRecorder;
    private final SiteSettingRegistry registry;
    private final ApplicationEventPublisher events;

    public SiteSettingService(SiteSettingRepository repository, AuditRecorder auditRecorder,
                              SiteSettingRegistry registry, ApplicationEventPublisher events) {
        this.repository = repository;
        this.auditRecorder = auditRecorder;
        this.registry = registry;
        this.events = events;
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
        var definition = registry.find(request.settingKey());
        String value = definition.map(known -> known.normalize(request.settingValue()).orElseThrow(() ->
                new BusinessException(HttpStatus.BAD_REQUEST, known.invalidMessage())))
                .orElse(request.settingValue());
        // A known setting keeps its own type, whatever the client sent.
        String valueType = definition.map(SiteSettingDefinition::valueType).orElse(request.valueType());
        SiteSetting setting = repository.findById(request.settingKey()).orElseGet(() ->
                new SiteSetting(request.settingKey(), value, valueType, request.description()));
        setting.setSettingValue(value);
        setting.setValueType(valueType);
        if (request.description() != null) {
            setting.setDescription(request.description());
        }
        SiteSetting saved = repository.saveAndFlush(setting);
        auditRecorder.recordAdminAction(AuditAction.SITE_SETTING_UPDATE, saved.getSettingKey());
        events.publishEvent(new SiteSettingChangedEvent(saved.getSettingKey()));
        return toResponse(saved);
    }

    private SiteSettingResponse toResponse(SiteSetting setting) {
        return new SiteSettingResponse(setting.getSettingKey(), setting.getSettingValue(),
                setting.getValueType(), setting.getDescription(), setting.getUpdatedAt());
    }
}
