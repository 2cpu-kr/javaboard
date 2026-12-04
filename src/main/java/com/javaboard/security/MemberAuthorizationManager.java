package com.javaboard.security;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Member pages ({@code /my/**}): a signed-in member, not an administrator. Administrators manage their account
 * in the admin area. Whether the account is still ACTIVE is checked per request by {@link SessionAccountGuard}.
 */
@Component
public class MemberAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    @Override
    public AuthorizationDecision authorize(Supplier<? extends Authentication> authentication,
                                           RequestAuthorizationContext context) {
        var current = authentication.get();
        return new AuthorizationDecision(current != null && current.isAuthenticated()
                && current.getPrincipal() instanceof DatabaseUserPrincipal principal
                && principal.getAdminUserId() == null);
    }
}
