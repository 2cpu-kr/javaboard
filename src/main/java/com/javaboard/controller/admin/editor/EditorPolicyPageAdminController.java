package com.javaboard.controller.admin.editor;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.editor.EditorPolicyAdminService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The web editor screen: the features administrators allow or forbid, and the rules that always hold. */
@AdminMenu(value = EditorPolicyAdminService.MENU, label = "웹편집기", group = "게시판", order = 42,
        icon = "m16.862 4.487 1.687-1.688a1.875 1.875 0 1 1 2.652 2.652L10.582 16.07a4.5 4.5 0 0 1-1.897 1.13L6 18l.8-2.685a4.5 4.5 0 0 1 1.13-1.897l8.932-8.931Zm0 0L19.5 7.125M18 14v4.75A2.25 2.25 0 0 1 15.75 21H5.25A2.25 2.25 0 0 1 3 18.75V8.25A2.25 2.25 0 0 1 5.25 6H10")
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
