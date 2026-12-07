package com.javaboard.controller.member;

import com.javaboard.controller.site.SitePage;
import com.javaboard.dto.member.FindPasswordForm;
import com.javaboard.dto.member.FindUsernameForm;
import com.javaboard.dto.member.ResetPasswordForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.service.member.recovery.AccountRecoveryService;
import com.javaboard.service.member.recovery.PasswordResetService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

/**
 * Username and password recovery by email ({@code templates/find-id.html}, {@code find-password.html},
 * {@code reset-password.html}); open to everyone, 404 until mail is set up. The find pages answer "sent" whatever was
 * typed, so they never tell who is a member.
 */
@SitePage
public class AccountRecoveryController {

    private final AccountRecoveryService recovery;
    private final PasswordResetService passwordReset;

    public AccountRecoveryController(AccountRecoveryService recovery, PasswordResetService passwordReset) {
        this.recovery = recovery;
        this.passwordReset = passwordReset;
    }

    @GetMapping("/find-id")
    public String findIdPage(Model model) {
        requireAvailable();
        model.addAttribute("form", new FindUsernameForm());
        return "find-id";
    }

    @PostMapping("/find-id")
    public String findId(@Valid @ModelAttribute("form") FindUsernameForm form, BindingResult result) {
        requireAvailable();
        if (result.hasErrors()) {
            return "find-id";
        }
        recovery.sendUsername(form.getEmail());
        return "redirect:/find-id?sent";
    }

    @GetMapping("/find-password")
    public String findPasswordPage(Model model) {
        requireAvailable();
        model.addAttribute("form", new FindPasswordForm());
        return "find-password";
    }

    @PostMapping("/find-password")
    public String findPassword(@Valid @ModelAttribute("form") FindPasswordForm form, BindingResult result) {
        requireAvailable();
        if (result.hasErrors()) {
            return "find-password";
        }
        recovery.sendResetLink(form.getUsername(), form.getEmail());
        return "redirect:/find-password?sent";
    }

    /** The mailed link; the token is kept out of the referrer of anything the page loads. */
    @GetMapping(AccountRecoveryService.RESET_PATH)
    public String resetPage(@RequestParam(required = false) String token, Model model, HttpServletResponse response) {
        requireAvailable();
        response.setHeader("Referrer-Policy", "no-referrer");
        var form = new ResetPasswordForm();
        form.setToken(token);
        model.addAttribute("form", form);
        model.addAttribute("linkValid", passwordReset.valid(token));
        return "reset-password";
    }

    @PostMapping(AccountRecoveryService.RESET_PATH)
    public String reset(@Valid @ModelAttribute("form") ResetPasswordForm form, BindingResult result, Model model,
                        HttpServletResponse response) {
        requireAvailable();
        response.setHeader("Referrer-Policy", "no-referrer");
        model.addAttribute("linkValid", true);
        if (result.hasErrors()) {
            model.addAttribute("linkValid", passwordReset.valid(form.getToken()));
            return "reset-password";
        }
        try {
            passwordReset.reset(form.getToken(), form.getPassword());
        } catch (BusinessException e) {
            // The link stopped working while the form was open (used, expired, account changed).
            model.addAttribute("linkValid", false);
            return "reset-password";
        }
        return "redirect:/login?reset";
    }

    private void requireAvailable() {
        if (!recovery.available()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
