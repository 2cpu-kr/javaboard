package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import com.javaboard.security.CurrentAdmin;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Writes audit rows ({@code admin_access_logs}). Successful admin and member actions join the caller's transaction, so the log
 * and the change commit or roll back together; sign-ins and security failures are written in their own. No
 * credentials, request bodies or query strings are stored. Reading the logs is {@link AuditLogQueryService}.
 */
@Service
public class AuditRecorder {

    private final AdminAccessLogRepository repository;
    private final CurrentAdmin currentAdmin;
    private final EntityManager entityManager;

    public AuditRecorder(AdminAccessLogRepository repository, CurrentAdmin currentAdmin, EntityManager entityManager) {
        this.repository = repository;
        this.currentAdmin = currentAdmin;
        this.entityManager = entityManager;
    }

    /**
     * Records a successful action by the signed-in administrator in the caller's transaction,
     * so the log and the change commit or roll back together.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAdminAction(AuditAction action, String targetId) {
        recordAdminAction(action, targetId, null);
    }

    /** {@link #recordAdminAction(AuditAction, String)} with more detail (never secrets or personal data). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAdminAction(AuditAction action, String targetId, String detail) {
        var admin = currentAdmin.require();
        save(admin.getUser(), admin, action, targetId, detail);
    }

    /**
     * Records a successful action a member took on their own account (sign-up, profile change, withdrawal) in the
     * caller's transaction. The member is both the actor and the target; there is no administrator.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordMemberAction(AuditAction action, User member) {
        save(member, null, action, String.valueOf(member.getId()), null);
    }

    /** {@link #recordMemberAction(AuditAction, User)} with more detail, e.g. {@code provider=naver} for SNS links. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordMemberAction(AuditAction action, User member, String detail) {
        save(member, null, action, String.valueOf(member.getId()), detail);
    }

    /**
     * Records what a member did to something they wrote or manage (a board post, a comment) in the caller's
     * transaction: the member is the actor, {@code targetId} the content; there is no administrator.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordContentAction(AuditAction action, User member, Long targetId, String detail) {
        save(member, null, action, String.valueOf(targetId), detail);
    }

    private void save(User actor, AdminUser admin, AuditAction action, String targetId, String extraDetail) {
        var request = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
        String ipAddress = request != null ? request.getRemoteAddr() : null;
        String userAgent = request != null ? request.getHeader(HttpHeaders.USER_AGENT) : null;
        repository.save(new AdminAccessLog(actor, admin, action.name(), action.httpMethod(), action.path(),
                action.targetType(), targetId, true, ipAddress, userAgent,
                "username=" + actor.getUsername() + (extraDetail != null ? ", " + extraDetail : "")));
    }

    /**
     * Records a successful sign-in (who, from where) in its own transaction; there is no business change to join.
     * {@code action} is LOGIN_SUCCESS or ADMIN_LOGIN_SUCCESS (forms) or SOCIAL_LOGIN_SUCCESS (SNS, {@code detail} names the provider).
     * {@code adminUserId} is {@code null} for a member.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginSuccess(AuditAction action, Long userId, Long adminUserId, String ipAddress, String userAgent,
                                   String detail) {
        var user = entityManager.getReference(User.class, userId);
        var admin = adminUserId != null ? entityManager.getReference(AdminUser.class, adminUserId) : null;
        repository.save(new AdminAccessLog(user, admin, action.name(), action.httpMethod(), action.path(), null, null,
                true, ipAddress, userAgent, detail));
    }

    /** Records an authentication or authorization failure in its own transaction, so it stays when the request fails. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSecurityFailure(AuditAction action, String path, String reason, String ipAddress, String userAgent) {
        repository.save(new AdminAccessLog(null, null, action.name(), null,
                path, null, null, false, ipAddress, userAgent, reason));
    }
}
