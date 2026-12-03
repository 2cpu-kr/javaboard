package com.javaboard.controller.admin;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Supplies the values shared by the admin layout header.
 */
@ControllerAdvice(assignableTypes = {SiteSettingPageController.class, AdminDashboardController.class,
        AdminAuditLogController.class, AdminUserPageController.class, MemberPageController.class,
        MemberGroupPageController.class, WithdrawnMemberPageController.class})
public class AdminLayoutAdvice {

    @ModelAttribute("adminName")
    public String adminName(Authentication authentication) {
        return authentication == null ? "" : authentication.getName();
    }
}
