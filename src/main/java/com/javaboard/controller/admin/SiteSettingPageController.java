package com.javaboard.controller.admin;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Hidden
@Controller
public class SiteSettingPageController {

    @GetMapping(value = "/admin/settings", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public Resource settingsPage() {
        return new ClassPathResource("admin/site-settings.html");
    }
}
