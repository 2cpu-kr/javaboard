package com.javaboard.controller.admin;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Hidden
@Controller
public class AdminLoginPageController {

    private static final String LOGIN_ERROR =
            "<p class=\"login-error\" role=\"alert\">아이디 또는 비밀번호가 올바르지 않습니다.</p>";

    private final String template;

    public AdminLoginPageController() throws IOException {
        template = new ClassPathResource("admin/login.html").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping(value = "/login", produces = "text/html;charset=UTF-8")
    @ResponseBody
    public String loginPage(HttpServletRequest request, CsrfToken csrfToken) {
        String error = request.getParameterMap().containsKey("error") ? LOGIN_ERROR : "";
        return template.replace("<!-- LOGIN_ERROR -->", error)
                .replace("{{csrfName}}", HtmlUtils.htmlEscape(csrfToken.getParameterName()))
                .replace("{{csrfToken}}", HtmlUtils.htmlEscape(csrfToken.getToken()));
    }
}
