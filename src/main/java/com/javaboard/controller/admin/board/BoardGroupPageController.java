package com.javaboard.controller.admin.board;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.board.BoardGroupAdminService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = BoardGroupAdminService.MENU, label = "게시판 그룹")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class BoardGroupPageController {

    private final BoardGroupAdminService service;

    public BoardGroupPageController(BoardGroupAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/board-groups", produces = MediaType.TEXT_HTML_VALUE)
    public String boardGroups(Model model) {
        model.addAttribute("groups", service.findAll());
        return "admin/board-groups";
    }
}
