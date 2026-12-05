package com.javaboard.controller.admin.block;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.block.BotBlockAdminService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The bot block screen: blocked User-Agents with their blocked counts, the empty User-Agent switch and robots.txt. */
@AdminMenu(value = BotBlockAdminService.MENU, label = "봇 차단")
@AdminPage
public class BotBlockPageAdminController {

    private final BotBlockAdminService service;

    public BotBlockPageAdminController(BotBlockAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/bot-block", produces = MediaType.TEXT_HTML_VALUE)
    public String botBlock(Model model) {
        model.addAttribute("botBlock", service.view());
        return "admin/bot-block";
    }
}
