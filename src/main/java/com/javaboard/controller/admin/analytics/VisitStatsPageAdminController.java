package com.javaboard.controller.admin.analytics;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.analytics.VisitStatsQueryService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** The visitor statistics screen: today, yesterday, this month, all time, and a chosen month's days and its year. */
@AdminMenu(value = "visit-stats", label = "방문자 통계")
@AdminPage
public class VisitStatsPageAdminController {

    private final VisitStatsQueryService visits;

    public VisitStatsPageAdminController(VisitStatsQueryService visits) {
        this.visits = visits;
    }

    @GetMapping(value = "/admin/visit-stats", produces = MediaType.TEXT_HTML_VALUE)
    public String visitStatsPage(@RequestParam(required = false) String month, Model model) {
        model.addAttribute("stats", visits.stats(month));
        return "admin/visit-stats";
    }

}
