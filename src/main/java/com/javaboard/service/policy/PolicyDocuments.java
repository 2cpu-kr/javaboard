package com.javaboard.service.policy;

import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingDefinitions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * The site's policy documents, in footer order. Each keeps its current text as plain text in {@code site_settings}
 * (seeded empty); administrators edit it on {@code /admin/policies}. Add a document by adding it to {@link #DOCUMENTS}:
 * its setting, public page, footer link and admin form follow.
 */
@Component("policyDocuments")
public class PolicyDocuments implements SiteSettingDefinitions {

    /** The longest text a document may have, in characters. */
    public static final int MAX_LENGTH = 30_000;

    private static final List<PolicyDocument> DOCUMENTS = List.of(
            new PolicyDocument("terms", "이용약관", "policy.terms", false),
            new PolicyDocument("privacy", "개인정보처리방침", "policy.privacy", true));

    public List<PolicyDocument> all() {
        return DOCUMENTS;
    }

    public Optional<PolicyDocument> find(String id) {
        return DOCUMENTS.stream().filter(document -> document.id().equals(id)).findFirst();
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return DOCUMENTS.stream().map(document -> SiteSettingDefinition.text(document.settingKey(), "",
                document.title() + " 본문 (관리자 > 약관·방침 화면에서 수정)")).toList();
    }
}
