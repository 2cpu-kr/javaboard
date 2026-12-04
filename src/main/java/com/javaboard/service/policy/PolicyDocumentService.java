package com.javaboard.service.policy;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.dto.policy.PolicyDocumentView;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.DisplayTime;
import com.javaboard.service.settings.SiteSettingService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Reads and saves the policy documents ({@link PolicyDocuments}). Saving goes through {@link SiteSettingService}, so
 * it is audited as {@code SITE_SETTING_UPDATE} with the document's setting key, like any setting change.
 */
@Service
public class PolicyDocumentService {

    public static final String NOT_FOUND = "약관·방침 문서를 찾을 수 없습니다.";

    private final PolicyDocuments documents;
    private final SiteSettingRepository settings;
    private final SiteSettingService siteSettingService;
    private final DisplayTime displayTime;

    public PolicyDocumentService(PolicyDocuments documents, SiteSettingRepository settings,
                                 SiteSettingService siteSettingService, DisplayTime displayTime) {
        this.documents = documents;
        this.settings = settings;
        this.siteSettingService = siteSettingService;
        this.displayTime = displayTime;
    }

    @Transactional(readOnly = true)
    public List<PolicyDocumentView> all() {
        return documents.all().stream().map(this::view).toList();
    }

    /** The document with this id, or empty for an unknown id. */
    @Transactional(readOnly = true)
    public Optional<PolicyDocumentView> find(String id) {
        return documents.find(id).map(this::view);
    }

    /** Replaces the document's text (line breaks kept as {@code \n}). */
    @Transactional
    public PolicyDocumentView update(String id, String content) {
        var document = documents.find(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, NOT_FOUND));
        var text = content.replace("\r\n", "\n").replace('\r', '\n');
        siteSettingService.updateSetting(new SiteSettingUpdateRequest(document.settingKey(), text, "STRING", null));
        return view(document);
    }

    private PolicyDocumentView view(PolicyDocument document) {
        var stored = settings.findById(document.settingKey());
        var content = stored.map(SiteSetting::getSettingValue).orElse("");
        var updatedAt = content.isBlank() ? null : stored.map(SiteSetting::getUpdatedAt).map(displayTime::formatDate).orElse(null);
        return new PolicyDocumentView(document.id(), document.title(), content, updatedAt);
    }
}
