package com.javaboard.controller.admin.settings;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.service.settings.SiteSettingLayoutService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = "settings", label = "사이트 설정")
@AdminPage
public class SiteSettingPageController {

    private final SiteSettingLayoutService layout;

    public SiteSettingPageController(SiteSettingLayoutService layout) {
        this.layout = layout;
    }

    @GetMapping(value = "/admin/settings", produces = MediaType.TEXT_HTML_VALUE)
    public String settingsPage(Model model) {
        model.addAttribute("settingsPage", layout.page());
        return "admin/site-settings";
    }
}
