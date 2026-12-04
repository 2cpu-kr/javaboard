package com.javaboard.controller.site;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The sign-in page ({@code templates/login.html}) for members and administrators: the username form (Spring Security
 * handles the submit) and the SNS buttons. Failures come back as {@code ?error=true}, {@code ?error=locked} while
 * sign-in attempts are refused, or {@code ?error=social...} from an SNS sign-in.
 */
@SitePage
public class LoginPageController {

    @GetMapping(value = "/login", produces = MediaType.TEXT_HTML_VALUE)
    public String loginPage() {
        return "login";
    }
}
