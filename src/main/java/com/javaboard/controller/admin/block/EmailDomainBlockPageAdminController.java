package com.javaboard.controller.admin.block;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.block.EmailDomainBlockAdminService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The email domain block screen: domains members may not use for their email. */
@AdminMenu(value = EmailDomainBlockAdminService.MENU, label = "이메일 도메인 차단", group = "차단", order = 22,
        icon = "M21.75 6.75v10.5a2.25 2.25 0 0 1-2.25 2.25h-15a2.25 2.25 0 0 1-2.25-2.25V6.75m19.5 0A2.25 2.25 0 0 0 19.5 4.5h-15a2.25 2.25 0 0 0-2.25 2.25m19.5 0v.243a2.25 2.25 0 0 1-1.07 1.916l-7.5 4.615a2.25 2.25 0 0 1-2.36 0L3.32 8.91a2.25 2.25 0 0 1-1.07-1.916V6.75")
@AdminPage
public class EmailDomainBlockPageAdminController {

    private final EmailDomainBlockAdminService service;

    public EmailDomainBlockPageAdminController(EmailDomainBlockAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/email-domain-blocks", produces = MediaType.TEXT_HTML_VALUE)
    public String emailDomainBlocks(Model model) {
        model.addAttribute("blocks", service.findAll());
        return "admin/email-domain-blocks";
    }
}
