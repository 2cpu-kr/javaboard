package com.javaboard.controller.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.audit.AdminAccessLogService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminAuditLogController {

    private final AdminAccessLogService auditService;

    public AdminAuditLogController(AdminAccessLogService auditService) {
        this.auditService = auditService;
    }

    /** Lists audit logs newest first; rows per page come from the {@code admin.page_size} setting. {@code page} is 1-based. */
    @GetMapping(value = "/admin/audit-logs", produces = MediaType.TEXT_HTML_VALUE)
    public String auditLogs(@RequestParam(defaultValue = "1") int page, Model model) {
        AdminListPage.show(model, "logs", page, auditService::findPage);
        return "admin/audit-logs";
    }
}
