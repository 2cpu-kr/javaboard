package com.javaboard.security.turnstile;

import com.javaboard.controller.site.SitePage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Sends a request to the Turnstile check when it is one of the chosen places and its IP and browser have no pass:
 * {@link TurnstilePlace#SITE} is a GET of any {@link SitePage} page (search engines on the exempt list go through),
 * the others match their own pages and form posts.
 */
class TurnstileInterceptor implements HandlerInterceptor {

    private final TurnstileGate gate;
    private final TurnstileSettings settings;

    TurnstileInterceptor(TurnstileGate gate, TurnstileSettings settings) {
        this.gate = gate;
        this.settings = settings;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!gate.active() || !needsCheck(request, handler) || gate.passed(request)) {
            return true;
        }
        response.sendRedirect(request.getContextPath() + TurnstileGate.challengeUrl(TurnstileGate.returnPath(request)));
        return false;
    }

    private boolean needsCheck(HttpServletRequest request, Object handler) {
        var places = settings.places();
        for (var place : places) {
            if (place.matches(request)) {
                return true;
            }
        }
        return places.contains(TurnstilePlace.SITE) && "GET".equals(request.getMethod())
                && handler instanceof HandlerMethod method && method.getBeanType().isAnnotationPresent(SitePage.class)
                && !settings.exempt(request.getHeader(HttpHeaders.USER_AGENT));
    }
}
