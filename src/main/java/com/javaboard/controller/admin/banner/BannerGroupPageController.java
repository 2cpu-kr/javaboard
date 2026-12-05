package com.javaboard.controller.admin.banner;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.domain.banner.BannerSlot;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.banner.BannerGroupAdminService;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@AdminMenu(value = BannerGroupAdminService.MENU, label = "배너 그룹")
@AdminPage
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class BannerGroupPageController {

    private final BannerGroupAdminService service;

    public BannerGroupPageController(BannerGroupAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/banner-groups", produces = MediaType.TEXT_HTML_VALUE)
    public String bannerGroups(Model model) {
        model.addAttribute("groups", service.findAll());
        model.addAttribute("slots", BannerSlot.values());
        return "admin/banner-groups";
    }
}
