package com.javaboard.controller.admin.block;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.block.BotBlockAdminService;
import com.javaboard.service.block.TurnstileAdminService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The bot block screen: blocked User-Agents with their blocked counts, the empty User-Agent switch, robots.txt and the
 * Cloudflare Turnstile check.
 */
@AdminMenu(value = BotBlockAdminService.MENU, label = "봇 차단", group = "차단", order = 21,
        icon = "M8.25 3v1.5M4.5 8.25H3m18 0h-1.5M4.5 12H3m18 0h-1.5m-15 3.75H3m18 0h-1.5M8.25 19.5V21M12 3v1.5m0 15V21m3.75-18v1.5m0 15V21m-9-1.5h10.5a2.25 2.25 0 0 0 2.25-2.25V6.75a2.25 2.25 0 0 0-2.25-2.25H6.75A2.25 2.25 0 0 0 4.5 6.75v10.5a2.25 2.25 0 0 0 2.25 2.25Zm.75-12h9v9h-9v-9Z")
@AdminPage
public class BotBlockPageAdminController {

    private final BotBlockAdminService service;
    private final TurnstileAdminService turnstile;

    public BotBlockPageAdminController(BotBlockAdminService service, TurnstileAdminService turnstile) {
        this.service = service;
        this.turnstile = turnstile;
    }

    @GetMapping(value = "/admin/bot-block", produces = MediaType.TEXT_HTML_VALUE)
    public String botBlock(Model model) {
        model.addAttribute("botBlock", service.view());
        model.addAttribute("turnstile", turnstile.view());
        return "admin/bot-block";
    }
}
