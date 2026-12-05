package com.javaboard.controller.admin.board;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.board.DeletedCommentDisplay;
import com.javaboard.service.attachment.AttachmentLimits;
import com.javaboard.service.attachment.AttachmentNames;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.board.BoardAdminService;
import com.javaboard.service.board.BoardGroupAdminService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = BoardAdminService.MENU, label = "게시판 관리")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class BoardPageController {

    private final BoardAdminService boards;
    private final BoardGroupAdminService groups;
    private final AttachmentLimits attachmentLimits;

    public BoardPageController(BoardAdminService boards, BoardGroupAdminService groups, AttachmentLimits attachmentLimits) {
        this.boards = boards;
        this.groups = groups;
        this.attachmentLimits = attachmentLimits;
    }

    @GetMapping(value = "/admin/boards", produces = MediaType.TEXT_HTML_VALUE)
    public String boards(Model model) {
        model.addAttribute("boards", boards.findAll());
        model.addAttribute("groups", groups.findAll());
        model.addAttribute("commentDisplays", DeletedCommentDisplay.values());
        model.addAttribute("attachmentServerMax", AttachmentNames.size(attachmentLimits.serverMaxBytes()));
        return "admin/boards";
    }
}
