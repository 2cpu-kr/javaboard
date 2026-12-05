package com.javaboard.controller.admin.banner;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.banner.BannerSettings;
import com.javaboard.service.banner.BannerStatsQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@AdminMenu(value = BannerStatsQueryService.MENU, label = "배너 통계")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class BannerStatsPageController {

    private final BannerStatsQueryService stats;
    private final BannerSettings settings;

    public BannerStatsPageController(BannerStatsQueryService stats, BannerSettings settings) {
        this.stats = stats;
        this.settings = settings;
    }

    @GetMapping(value = "/admin/banner-stats", produces = MediaType.TEXT_HTML_VALUE)
    public String bannerStats(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                              @RequestParam(required = false) Long banner, Model model) {
        model.addAttribute("stats", stats.stats(from, to, banner));
        model.addAttribute("flushSeconds", settings.flushSeconds());
        return "admin/banner-stats";
    }
}
