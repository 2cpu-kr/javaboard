package com.javaboard.controller.admin.audit;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminListPage;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.audit.AuditLogQueryService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@AdminMenu(value = "audit-logs", label = "관리자 감사 로그")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminAuditLogController {

    private final AuditLogQueryService auditLogs;

    public AdminAuditLogController(AuditLogQueryService auditLogs) {
        this.auditLogs = auditLogs;
    }

    /** Lists audit logs newest first; rows per page come from the {@code admin.page_size} setting. {@code page} is 1-based. */
    @GetMapping(value = "/admin/audit-logs", produces = MediaType.TEXT_HTML_VALUE)
    public String auditLogs(@RequestParam(defaultValue = "1") int page, Model model) {
        AdminListPage.show(model, "logs", page, auditLogs::findPage);
        return "admin/audit-logs";
    }
}
