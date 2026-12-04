package com.javaboard.security.social;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Providers that answer with a cross-site POST to {@code /login/oauth2/code/<id>} (Apple with
 * {@code response_mode=form_post}): browsers do not send the SameSite=Lax session cookie with it, so the stored
 * authorization request would be missing. This answers the POST with a 303 redirect to the same address as a GET
 * carrying only the authorization response ({@code code}, {@code state}, {@code error}); a top-level GET sends the
 * cookie. Runs before the CSRF check, which the provider's POST cannot pass. Parameters are never logged.
 */
public class FormPostCallbackBridge extends OncePerRequestFilter {

    static final String CALLBACK_PREFIX = "/login/oauth2/code/";
    private static final List<String> RESPONSE_PARAMETERS = List.of("code", "state", "error");

    private final SocialProviders providers;

    public FormPostCallbackBridge(SocialProviders providers) {
        this.providers = providers;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }
        var path = request.getRequestURI().substring(request.getContextPath().length());
        if (!path.startsWith(CALLBACK_PREFIX)) {
            return true;
        }
        var id = path.substring(CALLBACK_PREFIX.length());
        return providers.find(id).filter(SocialProvider::postsCallback).isEmpty();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var target = new StringBuilder(request.getRequestURI());
        char separator = '?';
        for (var name : RESPONSE_PARAMETERS) {
            var value = request.getParameter(name);
            if (value != null) {
                target.append(separator).append(name).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
                separator = '&';
            }
        }
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", target.toString());
    }
}
