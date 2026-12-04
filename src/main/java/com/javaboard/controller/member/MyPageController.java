package com.javaboard.controller.member;

import com.javaboard.controller.FormErrors;
import com.javaboard.dto.member.ProfileForm;
import com.javaboard.dto.member.WithdrawForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.member.MemberSelfService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * The member's own page ({@code templates/my/profile.html}): change the profile, or withdraw (which signs the
 * member out and ends the session). Only signed-in members reach it ({@code MemberAuthorizationManager}).
 */
@Hidden
@Controller
@RequestMapping("/my")
public class MyPageController {

    private static final String VIEW = "my/profile";

    private final MemberSelfService memberSelfService;

    public MyPageController(MemberSelfService memberSelfService) {
        this.memberSelfService = memberSelfService;
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal DatabaseUserPrincipal principal, Model model) {
        var profile = memberSelfService.profile(principal.getUserId());
        model.addAttribute("form", new ProfileForm(profile.nickname(), profile.email()));
        model.addAttribute("withdrawForm", new WithdrawForm());
        return show(principal, model);
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal DatabaseUserPrincipal principal,
                                @Valid @ModelAttribute("form") ProfileForm form, BindingResult result, Model model) {
        model.addAttribute("withdrawForm", new WithdrawForm());
        if (result.hasErrors()) {
            return show(principal, model);
        }
        try {
            memberSelfService.updateProfile(principal.getUserId(), form);
        } catch (BusinessException e) {
            FormErrors.reject(result, e);
            return show(principal, model);
        }
        return "redirect:/my/profile?updated";
    }

    @PostMapping("/withdraw")
    public String withdraw(@AuthenticationPrincipal DatabaseUserPrincipal principal,
                           @Valid @ModelAttribute("withdrawForm") WithdrawForm form, BindingResult result, Model model,
                           Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        if (!result.hasErrors()) {
            try {
                memberSelfService.withdraw(principal.getUserId(), form.getPassword());
                // Signs out and ends the session (the session row is removed from the store).
                new SecurityContextLogoutHandler().logout(request, response, authentication);
                return "redirect:/login?withdrawn";
            } catch (BusinessException e) {
                FormErrors.reject(result, e);
            }
        }
        var profile = memberSelfService.profile(principal.getUserId());
        model.addAttribute("form", new ProfileForm(profile.nickname(), profile.email()));
        // The page opens the withdrawal dialog again to show the error.
        model.addAttribute("withdrawOpen", true);
        return show(principal, model);
    }

    private String show(DatabaseUserPrincipal principal, Model model) {
        model.addAttribute("profile", memberSelfService.profile(principal.getUserId()));
        return VIEW;
    }
}
