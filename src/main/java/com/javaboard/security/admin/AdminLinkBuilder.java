package com.javaboard.security.admin;

import org.springframework.stereotype.Component;
import org.thymeleaf.context.IExpressionContext;
import org.thymeleaf.context.IWebContext;
import org.thymeleaf.linkbuilder.StandardLinkBuilder;
import org.thymeleaf.spring6.SpringTemplateEngine;

/**
 * Template links ({@code @{/admin/...}}) with the secret admin path ({@link AdminAccess#prefix()}), on admin and site
 * pages alike. Done here rather than in {@code encodeURL}, which Spring Security turns off and the content-hash
 * address resolver answers without passing on.
 */
@Component
public class AdminLinkBuilder extends StandardLinkBuilder {

    private final AdminAccess access;

    public AdminLinkBuilder(AdminAccess access, SpringTemplateEngine engine) {
        this.access = access;
        if (!access.prefix().isEmpty()) {
            engine.setLinkBuilder(this);
        }
    }

    @Override
    protected String processLink(IExpressionContext context, String link) {
        var processed = super.processLink(context, link);
        if (!(context instanceof IWebContext web)) {
            return processed;
        }
        var request = web.getExchange().getRequest();
        return access.secret(processed, request.getApplicationPath(), request.getServerName());
    }
}
