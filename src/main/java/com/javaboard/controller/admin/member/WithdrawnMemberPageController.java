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

@AdminMenu(value = "withdrawn-members", label = "탈퇴 회원")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class WithdrawnMemberPageController {

    private final MemberQueryService service;

    public WithdrawnMemberPageController(MemberQueryService service) {
        this.service = service;
    }

    /** Lists withdrawn members, newest sign-up first, paged by {@code admin.page_size}. {@code page} is 1-based. */
    @GetMapping(value = "/admin/withdrawn-members", produces = MediaType.TEXT_HTML_VALUE)
    public String withdrawnMembers(@RequestParam(defaultValue = "1") int page, Model model) {
        AdminListPage.show(model, "members", page, service::findWithdrawnPage);
        return "admin/withdrawn-members";
    }
}
