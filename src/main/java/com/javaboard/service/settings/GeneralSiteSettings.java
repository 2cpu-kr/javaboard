package com.javaboard.service.settings;

import org.springframework.stereotype.Component;

import java.util.List;

/** Settings that no feature reads yet; seeded so administrators find them on the settings screen. */
@Component
public class GeneralSiteSettings implements SiteSettingDefinitions {

    @Override
    public String settingGroup() {
        return "사이트";
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(
                SiteSettingDefinition.text("site.title", "Javaboard", "사이트 제목"),
                SiteSettingDefinition.text("site.description", "커뮤니티 게시판", "사이트 설명"),
                SiteSettingDefinition.bool("point.enabled", false, "포인트 시스템 사용 여부"),
                SiteSettingDefinition.text("analytics.script", "", "방문자 분석 스크립트"));
    }
}
