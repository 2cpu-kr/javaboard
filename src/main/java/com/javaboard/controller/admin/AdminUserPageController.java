package com.javaboard.controller.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.admin.AdminUserService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Hidden
@Controller
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminUserPageController {

    private final AdminUserService service;

    public AdminUserPageController(AdminUserService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/users", produces = MediaType.TEXT_HTML_VALUE)
    public String users(Model model, Authentication authentication, CsrfToken csrfToken) {
        // Load the token now so the XSRF-TOKEN cookie is set before the page's script sends API requests.
        csrfToken.getToken();
        model.addAttribute("users", service.findAll());
        // Only used to show or hide controls; the API and service check the role again.
        boolean superAdmin = hasAuthority(authentication, "ROLE_" + AdminRoles.SUPER_ADMIN);
        model.addAttribute("canManage", superAdmin);
        // Shown in the notice so it is clear which account and role the session is using.
        model.addAttribute("currentRole", superAdmin ? AdminRoles.SUPER_ADMIN
                : hasAuthority(authentication, "ROLE_" + AdminRoles.ADMIN) ? AdminRoles.ADMIN : "USER");
        model.addAttribute("currentAdminId", authentication.getPrincipal() instanceof DatabaseUserPrincipal principal
                ? principal.getAdminUserId() : null);
        return "admin/users";
    }

    private static boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities().stream().anyMatch(granted -> authority.equals(granted.getAuthority()));
    }
}
