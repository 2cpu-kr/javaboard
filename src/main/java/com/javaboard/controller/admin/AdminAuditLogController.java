package com.javaboard.controller.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.common.PageNavigation;
import com.javaboard.service.audit.AdminAccessLogService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Hidden
@Controller
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminAuditLogController {

    private final AdminAccessLogService auditService;

    public AdminAuditLogController(AdminAccessLogService auditService) {
        this.auditService = auditService;
    }

    /** Lists audit logs newest first; rows per page come from the {@code admin.page_size} setting. {@code page} is 1-based. */
    @GetMapping(value = "/admin/audit-logs", produces = MediaType.TEXT_HTML_VALUE)
    public String auditLogs(@RequestParam(defaultValue = "1") int page, Model model) {
        var logs = auditService.findPage(page);
        if (logs.getTotalPages() > 0 && logs.getNumber() >= logs.getTotalPages()) {
            // A page past the end (e.g. after the page size grew) shows the last page instead of an empty table.
            logs = auditService.findPage(logs.getTotalPages());
        }
        model.addAttribute("logs", logs);
        model.addAttribute("nav", PageNavigation.of(logs.getNumber() + 1, logs.getTotalPages()));
        return "admin/audit-logs";
    }
}
