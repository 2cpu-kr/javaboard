package com.javaboard.controller.app;

import com.javaboard.exception.BusinessException;
import com.javaboard.security.app.AppHandoff;
import com.javaboard.security.social.SocialProviders;
import com.javaboard.service.app.AppSignInCodeService;
import com.javaboard.controller.site.SitePage;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Where the member app opens its browser for an SNS sign-in or sign-up: {@code /app/social/<provider>?challenge=...}
 * marks the browser's session for the app ({@link AppHandoff}) and goes on to the provider like the web's SNS button.
 * A site address (it uses the browser's session, like the pages that may follow), not part of {@code /api/v1}.
 */
@SitePage
public class AppSocialStartController {

    private final AppHandoff handoff;
    private final SocialProviders providers;

    public AppSocialStartController(AppHandoff handoff, SocialProviders providers) {
        this.handoff = handoff;
        this.providers = providers;
    }

    @GetMapping(AppHandoff.START + "{provider}")
    public String start(@PathVariable String provider, @RequestParam(required = false) String challenge,
                        HttpServletRequest request) {
        if (providers.findByRegistrationId(provider) == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "사용할 수 없는 SNS입니다.");
        }
        if (!AppSignInCodeService.validChallenge(challenge)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "앱에서 다시 시작해 주세요.");
        }
        handoff.start(request, challenge);
        return "redirect:/oauth2/authorization/" + provider;
    }
}
