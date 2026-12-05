package com.javaboard.controller.admin.banner;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.banner.BannerDevice;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.banner.BannerAdminService;
import com.javaboard.service.banner.BannerGroupAdminService;
import com.javaboard.service.banner.BannerSettings;
import com.javaboard.service.settings.ServiceTimeZone;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = BannerAdminService.MENU, label = "배너 관리")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class BannerPageController {

    private final BannerAdminService banners;
    private final BannerGroupAdminService groups;
    private final BannerSettings settings;
    private final ServiceTimeZone serviceTimeZone;

    public BannerPageController(BannerAdminService banners, BannerGroupAdminService groups, BannerSettings settings,
                                ServiceTimeZone serviceTimeZone) {
        this.banners = banners;
        this.groups = groups;
        this.settings = settings;
        this.serviceTimeZone = serviceTimeZone;
    }

    @GetMapping(value = "/admin/banners", produces = MediaType.TEXT_HTML_VALUE)
    public String banners(Model model) {
        model.addAttribute("banners", banners.findAll());
        model.addAttribute("groups", groups.findAll());
        model.addAttribute("devices", BannerDevice.values());
        model.addAttribute("flushSeconds", settings.flushSeconds());
        model.addAttribute("minFlushSeconds", BannerSettings.MIN_FLUSH_SECONDS);
        model.addAttribute("maxFlushSeconds", BannerSettings.MAX_FLUSH_SECONDS);
        model.addAttribute("timeZone", serviceTimeZone.zone().getId());
        return "admin/banners";
    }
}
