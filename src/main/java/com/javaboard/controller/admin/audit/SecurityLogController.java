package com.javaboard.controller.admin.audit;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.audit.SecurityAuditLogReader;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Sign-ins and refused requests, newest first; rows per page come from {@code admin.page_size}. */
@AdminMenu(value = "security-logs", label = "보안 로그")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class SecurityLogController {

    private final SecurityAuditLogReader logs;

    public SecurityLogController(SecurityAuditLogReader logs) {
        this.logs = logs;
    }

    @GetMapping(value = "/admin/security-logs", produces = MediaType.TEXT_HTML_VALUE)
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        return AuditLogScreen.SECURITY.show(model, page, logs);
    }
}
