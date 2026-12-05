package com.javaboard.controller.admin.audit;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.audit.BoardAuditLogReader;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Members' posts and comments on boards, newest first; rows per page come from {@code admin.page_size}. */
@AdminMenu(value = "board-audit-logs", label = "게시판 감사 로그")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class BoardAuditLogController {

    private final BoardAuditLogReader logs;

    public BoardAuditLogController(BoardAuditLogReader logs) {
        this.logs = logs;
    }

    @GetMapping(value = "/admin/board-audit-logs", produces = MediaType.TEXT_HTML_VALUE)
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        return AuditLogScreen.BOARD.show(model, page, logs);
    }
}
