package com.javaboard.controller.admin.block;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.block.IpBlockAdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The IP block screen: addresses and ranges refused on the public site. */
@AdminMenu(value = IpBlockAdminService.MENU, label = "IP 차단")
@AdminPage
public class IpBlockPageAdminController {

    private final IpBlockAdminService service;

    public IpBlockPageAdminController(IpBlockAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/ip-blocks", produces = MediaType.TEXT_HTML_VALUE)
    public String ipBlocks(HttpServletRequest request, Model model) {
        model.addAttribute("blocks", service.findAll(request.getRemoteAddr()));
        model.addAttribute("myAddress", request.getRemoteAddr());
        return "admin/ip-blocks";
    }
}
