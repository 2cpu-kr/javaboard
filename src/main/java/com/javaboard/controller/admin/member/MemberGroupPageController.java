package com.javaboard.controller.admin.member;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.member.MemberGroupAdminService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = "member-groups", label = "회원그룹 관리")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class MemberGroupPageController {

    private final MemberGroupAdminService service;

    public MemberGroupPageController(MemberGroupAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/member-groups", produces = MediaType.TEXT_HTML_VALUE)
    public String memberGroups(Model model) {
        model.addAttribute("groups", service.findAll());
        return "admin/member-groups";
    }
}
