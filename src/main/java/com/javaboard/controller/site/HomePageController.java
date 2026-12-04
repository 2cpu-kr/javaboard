package com.javaboard.controller.site;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The home page ({@code templates/index.html} in {@code layouts/default.html}), open to everyone. The sidebar shows a
 * login card or, once signed in, the account's profile card ({@link SiteLayoutAdvice}).
 */
@SitePage
public class HomePageController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return "index";
    }
}
