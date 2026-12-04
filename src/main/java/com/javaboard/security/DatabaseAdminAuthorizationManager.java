package com.javaboard.security;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.repository.security.AdminUserRepository;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
public class DatabaseAdminAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final AuthorizationManager<RequestAuthorizationContext> roleCheck =
            AuthorityAuthorizationManager.hasAnyRole(AdminRoles.ALL.toArray(String[]::new));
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
        // SessionAccountGuard already read the account for this session request.
        var checked = SessionAccountGuard.checkedAdminAccess(context.getRequest());
        if (checked.isPresent()) {
            return new AuthorizationDecision(checked.get());
        }
        // A browser session may predate revocation of the account or its administrator role.
        return new AuthorizationDecision(repository.existsByIdAndUser_IdAndIsActiveTrueAndUser_StatusAndAdminRoleIn(
                principal.getAdminUserId(), principal.getUserId(), MemberStatus.ACTIVE.name(), AdminRoles.ALL));
    }
}
