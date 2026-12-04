package com.javaboard.security;

import com.javaboard.repository.security.AdminUserRepository;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

@Component
public class DatabaseAdminAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private static final List<String> ADMIN_ROLES = List.of("ADMIN", "SUPER_ADMIN");
    private final AuthorizationManager<RequestAuthorizationContext> roleCheck =
            AuthorityAuthorizationManager.hasAnyRole(ADMIN_ROLES.toArray(String[]::new));
    private final AdminUserRepository repository;

    public DatabaseAdminAuthorizationManager(AdminUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public AuthorizationDecision authorize(Supplier<? extends Authentication> authentication,
                                           RequestAuthorizationContext context) {
        var roleDecision = roleCheck.authorize(authentication, context);
        if (roleDecision == null || !roleDecision.isGranted()
                || !(authentication.get().getPrincipal() instanceof DatabaseUserPrincipal principal)
                || principal.getAdminUserId() == null) {
            return new AuthorizationDecision(false);
        }
        // CredentialSessionGuard already read the account for this session request.
        if (context.getRequest().getAttribute(CredentialSessionGuard.ADMIN_ACCESS_ATTRIBUTE) instanceof Boolean checked) {
            return new AuthorizationDecision(checked);
        }
        // A browser session may predate revocation of the account or its administrator role.
        return new AuthorizationDecision(repository.existsByIdAndUser_IdAndIsActiveTrueAndUser_StatusAndAdminRoleIn(
                principal.getAdminUserId(), principal.getUserId(), "ACTIVE", ADMIN_ROLES));
    }
}
