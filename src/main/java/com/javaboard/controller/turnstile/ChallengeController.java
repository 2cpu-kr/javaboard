package com.javaboard.controller.turnstile;

import com.javaboard.config.PageContentSecurityPolicy;
import com.javaboard.security.turnstile.TurnstileGate;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The Cloudflare Turnstile check page ({@value TurnstileGate#CHALLENGE}): Cloudflare's widget, then back to
 * {@code next} with a pass. A page of its own, not a site page, so the site-wide check never sends it to itself; it
 * alone may load Cloudflare's script ({@link PageContentSecurityPolicy#allowTurnstile}).
 */
@Controller
@Hidden
public class ChallengeController {

    private final TurnstileGate gate;

    public ChallengeController(TurnstileGate gate) {
        this.gate = gate;
    }

    @GetMapping(value = TurnstileGate.CHALLENGE, produces = MediaType.TEXT_HTML_VALUE)
    public String challenge(@RequestParam(required = false) String next, HttpServletRequest request, Model model) {
        var target = TurnstileGate.safeNext(next);
        if (!gate.active() || gate.passed(request)) {
            return "redirect:" + target;
        }
        return page(target, false, request, model);
    }

    @PostMapping(TurnstileGate.CHALLENGE)
    public String check(@RequestParam(required = false) String next,
                        @RequestParam(name = "cf-turnstile-response", required = false) String token,
                        HttpServletRequest request, HttpServletResponse response, Model model) {
        var target = TurnstileGate.safeNext(next);
        if (!gate.active() || gate.pass(request, response, token)) {
            return "redirect:" + target;
        }
        return page(target, true, request, model);
    }

    private String page(String next, boolean failed, HttpServletRequest request, Model model) {
        PageContentSecurityPolicy.allowTurnstile(request);
        model.addAttribute("next", next);
        model.addAttribute("siteKey", gate.siteKey());
        model.addAttribute("turnstileScript", PageContentSecurityPolicy.TURNSTILE_SCRIPT);
        model.addAttribute("failed", failed);
        return "challenge";
    }
}
