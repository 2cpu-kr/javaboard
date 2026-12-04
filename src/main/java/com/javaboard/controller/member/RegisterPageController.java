package com.javaboard.controller.member;

import com.javaboard.controller.FormErrors;
import com.javaboard.dto.member.RegisterForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.service.member.MemberSelfService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

/** The sign-up page ({@code templates/register.html}); open to everyone. A new member then signs in. */
@Hidden
@Controller
public class RegisterPageController {

    private final MemberSelfService memberSelfService;

    public RegisterPageController(MemberSelfService memberSelfService) {
        this.memberSelfService = memberSelfService;
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult result) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            memberSelfService.register(form);
        } catch (BusinessException e) {
            FormErrors.reject(result, e);
            return "register";
        }
        return "redirect:/login?registered";
    }
}
