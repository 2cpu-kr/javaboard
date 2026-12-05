package com.javaboard.controller.admin.editor;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.editor.EditorPolicyAdminService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The web editor screen: the features administrators allow or forbid, and the rules that always hold. */
@AdminMenu(value = EditorPolicyAdminService.MENU, label = "웹편집기")
@AdminPage
public class EditorPolicyPageAdminController {

    private final EditorPolicyAdminService service;

    public EditorPolicyPageAdminController(EditorPolicyAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/admin/editor", produces = MediaType.TEXT_HTML_VALUE)
    public String editor(Model model) {
        model.addAttribute("policy", service.view());
        return "admin/editor";
    }
}
