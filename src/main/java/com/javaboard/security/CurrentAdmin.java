package com.javaboard.security;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.security.AdminUserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resolves the signed-in administrator and re-checks it against the database, so a session whose
 * account was deactivated, withdrawn or demoted after login is not trusted.
 */
@Component
public class CurrentAdmin {

    private final AdminUserRepository adminUserRepository;

    public CurrentAdmin(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    /** The active ADMIN or SUPER_ADMIN making the request. */
    @Transactional(propagation = Propagation.MANDATORY)
    public AdminUser require() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof DatabaseUserPrincipal principal)
                || principal.getAdminUserId() == null) {
            throw new AccessDeniedException("An authenticated database administrator is required");
        }
        return adminUserRepository.findByIdAndUser_Id(principal.getAdminUserId(), principal.getUserId())
                .filter(candidate -> Boolean.TRUE.equals(candidate.getIsActive()))
                .filter(candidate -> MemberStatus.ACTIVE.name().equals(candidate.getUser().getStatus()))
                .filter(candidate -> AdminRoles.ALL.contains(candidate.getAdminRole()))
                .orElseThrow(() -> new AccessDeniedException("The administrator no longer has access"));
    }

    /** The active SUPER_ADMIN making the request. */
    @Transactional(propagation = Propagation.MANDATORY)
    public AdminUser requireSuperAdmin() {
        var admin = require();
        if (!AdminRoles.SUPER_ADMIN.equals(admin.getAdminRole())) {
            throw new AccessDeniedException("A super administrator is required");
        }
        return admin;
    }
}
