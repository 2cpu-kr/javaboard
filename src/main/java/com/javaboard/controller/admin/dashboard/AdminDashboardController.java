package com.javaboard.controller.admin.dashboard;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.audit.AuditLogQueryService;
import com.javaboard.service.settings.SiteSettingService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Duration;
import java.time.Instant;

/** Admin landing page shown after login: summary cards and the most recent audit logs. */
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminDashboardController {

    static final int RECENT_LOG_COUNT = 5;
    static final Duration RECENT_WINDOW = Duration.ofHours(24);

    private final SiteSettingService settingService;
    private final AuditLogQueryService auditLogs;

    public AdminDashboardController(SiteSettingService settingService, AuditLogQueryService auditLogs) {
        this.settingService = settingService;
        this.auditLogs = auditLogs;
    }

    @GetMapping(value = "/admin/dashboard", produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard(Model model) {
        var since = Instant.now().minus(RECENT_WINDOW);
        model.addAttribute("settingCount", settingService.count());
        model.addAttribute("auditCount", auditLogs.countAll());
        model.addAttribute("recentSuccessCount", auditLogs.countSince(since, true));
        model.addAttribute("recentFailureCount", auditLogs.countSince(since, false));
        model.addAttribute("recentLogs", auditLogs.findRecent(RECENT_LOG_COUNT));
        return "admin/dashboard";
    }
}
