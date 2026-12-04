package com.javaboard.controller.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.settings.SiteSettingService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Duration;
import java.time.Instant;

/** Admin landing page shown after login: summary cards and the most recent audit logs. */
@Hidden
@Controller
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminDashboardController {

    static final int RECENT_LOG_COUNT = 5;
    static final Duration RECENT_WINDOW = Duration.ofHours(24);

    private final SiteSettingService settingService;
    private final AdminAccessLogService auditService;

    public AdminDashboardController(SiteSettingService settingService, AdminAccessLogService auditService) {
        this.settingService = settingService;
        this.auditService = auditService;
    }

    @GetMapping(value = "/admin/dashboard", produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard(Model model) {
        var since = Instant.now().minus(RECENT_WINDOW);
        model.addAttribute("settingCount", settingService.count());
        model.addAttribute("auditCount", auditService.countAll());
        model.addAttribute("recentSuccessCount", auditService.countSince(since, true));
        model.addAttribute("recentFailureCount", auditService.countSince(since, false));
        model.addAttribute("recentLogs", auditService.findRecent(RECENT_LOG_COUNT));
        return "admin/dashboard";
    }
}
