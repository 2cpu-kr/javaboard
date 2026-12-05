package com.javaboard.controller.admin.account;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRole;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.admin.AdminUserService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = "users", label = "관리자 관리")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class AdminUserPageController {

    private final AdminUserService service;

    public AdminUserPageController(AdminUserService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/users", produces = MediaType.TEXT_HTML_VALUE)
    public String users(Model model, Authentication authentication) {
        model.addAttribute("users", service.findAll());
        // Only used to show or hide controls; the API and service check the role again.
        boolean superAdmin = hasAuthority(authentication, AdminRole.SUPER_ADMIN.authority());
        model.addAttribute("canManage", superAdmin);
        // Shown in the notice so it is clear which account and role the session is using.
        model.addAttribute("currentRole", superAdmin ? AdminRole.SUPER_ADMIN.name()
                : hasAuthority(authentication, AdminRole.ADMIN.authority()) ? AdminRole.ADMIN.name() : "USER");
        model.addAttribute("currentAdminId", authentication.getPrincipal() instanceof DatabaseUserPrincipal principal
                ? principal.getAdminUserId() : null);
        return "admin/users";
    }

    private static boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities().stream().anyMatch(granted -> authority.equals(granted.getAuthority()));
    }
}
