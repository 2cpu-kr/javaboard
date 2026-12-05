package com.javaboard.controller.admin.settings;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminPage;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = "settings", label = "사이트 설정")
@AdminPage
public class SiteSettingPageController {

    @GetMapping(value = "/admin/settings", produces = MediaType.TEXT_HTML_VALUE)
    public String settingsPage() {
        return "admin/site-settings";
    }
}
