package com.javaboard.controller.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.service.member.MemberGroupAdminService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Hidden
@Controller
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class MemberGroupPageController {

    private final MemberGroupAdminService service;

    public MemberGroupPageController(MemberGroupAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/member-groups", produces = MediaType.TEXT_HTML_VALUE)
    public String memberGroups(Model model, CsrfToken csrfToken) {
        // Load the token now so the XSRF-TOKEN cookie is set before the page's script sends API requests.
        csrfToken.getToken();
        model.addAttribute("groups", service.findAll());
        return "admin/member-groups";
    }
}
