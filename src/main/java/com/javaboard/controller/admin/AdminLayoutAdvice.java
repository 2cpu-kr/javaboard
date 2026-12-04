package com.javaboard.controller.admin;

import com.javaboard.service.settings.ServiceTimeZone;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Supplies what the admin layout needs to every {@link AdminPage} controller.
 */
@ControllerAdvice(annotations = AdminPage.class)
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

    /** Loads the CSRF token now, so the XSRF-TOKEN cookie is set before the page's script sends API requests. */
    @ModelAttribute
    public void loadCsrfToken(HttpServletRequest request) {
        if (request.getAttribute(CsrfToken.class.getName()) instanceof CsrfToken token) {
            token.getToken();
        }
    }
}
