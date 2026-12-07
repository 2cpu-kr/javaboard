package com.javaboard.dto.settings;

import java.util.List;

/** The settings screen: the groups in order with their settings, then the settings in no group (미분류). */
public record SiteSettingsPageView(List<Group> groups, List<SiteSettingResponse> ungrouped) {

    public record Group(Long id, String name, List<SiteSettingResponse> settings) {
    }

    public int count() {
        return ungrouped.size() + groups.stream().mapToInt(group -> group.settings().size()).sum();
    }
}
