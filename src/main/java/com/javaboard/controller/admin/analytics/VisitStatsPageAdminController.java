package com.javaboard.controller.admin.analytics;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.analytics.VisitStatsQueryService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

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
        model.addAttribute("stats", visits.stats(parse(month)));
        return "admin/visit-stats";
    }

    /** {@code yyyy-MM}; anything else shows this month. */
    private static YearMonth parse(String month) {
        try {
            return month == null || month.isBlank() ? null : YearMonth.parse(month.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
