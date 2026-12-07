package com.javaboard.controller.point;

import com.javaboard.controller.site.SitePage;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.point.PointSettings;
import com.javaboard.service.point.PointQueryService;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** For signed-in members on site pages while the point system is on: their points ({@code memberPoints}). */
@ControllerAdvice(annotations = SitePage.class)
public class PointAdvice {

    private final PointSettings settings;
    private final PointQueryService points;

    public PointAdvice(PointSettings settings, PointQueryService points) {
        this.settings = settings;
        this.points = points;
    }

    @ModelAttribute
    public void points(Authentication authentication, Model model) {
        if (authentication != null && authentication.getPrincipal() instanceof DatabaseUserPrincipal principal
                && principal.getAdminUserId() == null && settings.enabled()) {
            points.balance(principal.getUserId()).ifPresent(balance -> model.addAttribute("memberPoints", balance));
        }
    }
}
