package com.javaboard.controller.admin.policy;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.service.policy.PolicyDocumentService;
import com.javaboard.service.policy.PolicyDocuments;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The admin screen for the policy documents: one plain-text form per document, saved through the policies API. */
@AdminMenu(value = "policies", label = "약관·방침")
@AdminPage
public class PolicyPageAdminController {

    private final PolicyDocumentService policies;

    public PolicyPageAdminController(PolicyDocumentService policies) {
        this.policies = policies;
    }

    @GetMapping(value = "/admin/policies", produces = MediaType.TEXT_HTML_VALUE)
    public String policiesPage(Model model) {
        model.addAttribute("policies", policies.all());
        model.addAttribute("maxLength", PolicyDocuments.MAX_LENGTH);
        return "admin/policies";
    }
}
