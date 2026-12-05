package com.javaboard.controller.admin.dashboard;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenuAccess;
import com.javaboard.service.audit.AuditLogQueryService;
import com.javaboard.service.settings.SiteSettingService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Duration;
import java.time.Instant;

/**
 * Admin landing page shown after login, open to every administrator: the settings card for those who may open the
 * settings menu, and the audit cards and most recent audit logs for those who may open the audit log menu.
 */
@AdminMenu(value = "dashboard", label = "대시보드", everyAdmin = true)
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminDashboardController {

    static final int RECENT_LOG_COUNT = 5;
    static final Duration RECENT_WINDOW = Duration.ofHours(24);

    private final SiteSettingService settingService;
    private final AuditLogQueryService auditLogs;
    private final AdminMenuAccess menuAccess;

    public AdminDashboardController(SiteSettingService settingService, AuditLogQueryService auditLogs,
                                    AdminMenuAccess menuAccess) {
        this.settingService = settingService;
        this.auditLogs = auditLogs;
        this.menuAccess = menuAccess;
    }

    @GetMapping(value = "/admin/dashboard", produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard(Model model) {
        boolean settings = menuAccess.canRead("settings");
        boolean audit = menuAccess.canRead("audit-logs");
        model.addAttribute("showSettings", settings);
        model.addAttribute("showAudit", audit);
        if (settings) {
            model.addAttribute("settingCount", settingService.count());
        }
        if (audit) {
            var since = Instant.now().minus(RECENT_WINDOW);
            model.addAttribute("auditCount", auditLogs.countAll());
            model.addAttribute("recentSuccessCount", auditLogs.countSince(since, true));
            model.addAttribute("recentFailureCount", auditLogs.countSince(since, false));
            model.addAttribute("recentLogs", auditLogs.findRecent(RECENT_LOG_COUNT));
        }
        return "admin/dashboard";
    }
}
