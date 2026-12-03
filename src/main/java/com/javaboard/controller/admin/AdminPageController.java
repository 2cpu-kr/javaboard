package com.javaboard.controller.admin;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Admin menu pages that are linked from the sidebar but not implemented yet.
 */
@Hidden
@Controller
public class AdminPageController {

    @GetMapping(value = "/admin/dashboard", produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard(Model model) {
        return comingSoon(model, "대시보드", "dashboard");
    }

    @GetMapping(value = "/admin/audit-logs", produces = MediaType.TEXT_HTML_VALUE)
    public String auditLogs(Model model) {
        return comingSoon(model, "감사 로그", "audit-logs");
    }

    private static String comingSoon(Model model, String pageTitle, String active) {
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("active", active);
        return "admin/coming-soon";
    }
}
