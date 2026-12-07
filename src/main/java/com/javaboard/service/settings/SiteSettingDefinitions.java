package com.javaboard.service.settings;

import java.util.List;

/**
 * Implemented by beans that own settings. {@link SiteSettingRegistry} collects every implementation, so a new
 * setting is added by declaring it here, without changing the settings service or the seed loader.
 */
public interface SiteSettingDefinitions {

    List<SiteSettingDefinition> siteSettings();

    /**
     * The settings screen group these settings start in (made when missing); administrators may rename and regroup
     * them afterwards.
     */
    default String settingGroup() {
        return "기타";
    }
}
