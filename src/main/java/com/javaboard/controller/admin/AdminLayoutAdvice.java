package com.javaboard.controller.admin;

import com.javaboard.service.settings.ServiceTimeZone;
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

    private final ServiceTimeZone serviceTimeZone;

    public AdminLayoutAdvice(ServiceTimeZone serviceTimeZone) {
        this.serviceTimeZone = serviceTimeZone;
    }

    @ModelAttribute("adminName")
    public String adminName(Authentication authentication) {
        return authentication == null ? "" : authentication.getName();
    }

    /** The zone the page's times are shown in (the {@code site.time_zone} setting), e.g. {@code Asia/Seoul}. */
    @ModelAttribute("serviceTimeZone")
    public String serviceTimeZone() {
        return serviceTimeZone.zone().getId();
    }
}
