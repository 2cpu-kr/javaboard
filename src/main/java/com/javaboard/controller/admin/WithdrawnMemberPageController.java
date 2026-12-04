package com.javaboard.controller.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.common.PageNavigation;
import com.javaboard.service.member.MemberAdminService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Hidden
@Controller
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class WithdrawnMemberPageController {

    private final MemberAdminService service;

    public WithdrawnMemberPageController(MemberAdminService service) {
        this.service = service;
    }

    /** Lists withdrawn members, newest sign-up first, paged by {@code admin.page_size}. {@code page} is 1-based. */
    @GetMapping(value = "/admin/withdrawn-members", produces = MediaType.TEXT_HTML_VALUE)
    public String withdrawnMembers(@RequestParam(defaultValue = "1") int page, Model model, CsrfToken csrfToken) {
        // Load the token now so the XSRF-TOKEN cookie is set before the page's script sends API requests.
        csrfToken.getToken();
        var members = service.findWithdrawnPage(page);
        if (members.getTotalPages() > 0 && members.getNumber() >= members.getTotalPages()) {
            members = service.findWithdrawnPage(members.getTotalPages());
        }
        model.addAttribute("members", members);
        model.addAttribute("nav", PageNavigation.of(members.getNumber() + 1, members.getTotalPages()));
        return "admin/withdrawn-members";
    }
}
