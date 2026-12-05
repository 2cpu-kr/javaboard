package com.javaboard.controller.admin.member;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminListPage;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.member.MemberQueryService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@AdminMenu(value = "members", label = "회원 관리")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class MemberPageController {

    private final MemberQueryService service;

    public MemberPageController(MemberQueryService service) {
        this.service = service;
    }

    /** Lists members newest first; rows per page come from the {@code admin.page_size} setting. {@code page} is 1-based. */
    @GetMapping(value = "/admin/members", produces = MediaType.TEXT_HTML_VALUE)
    public String members(@RequestParam(defaultValue = "1") int page, Model model) {
        AdminListPage.show(model, "members", page, service::findPage);
        model.addAttribute("groups", service.findGroups());
        return "admin/members";
    }
}
