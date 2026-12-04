package com.javaboard.controller.admin;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The sign-in form ({@code templates/admin/login.html}). Spring Security handles the submit; failures come back
 * as {@code ?error=true}, or {@code ?error=locked} while sign-in attempts are refused.
 */
@Hidden
@Controller
public class AdminLoginPageController {

    @GetMapping(value = "/login", produces = MediaType.TEXT_HTML_VALUE)
    public String loginPage() {
        return "admin/login";
    }
}
