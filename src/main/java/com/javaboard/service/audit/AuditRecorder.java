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
        var admin = currentAdmin.require();
        save(admin.getUser(), admin, action, targetId);
    }

    /**
     * Records a successful action a member took on their own account (sign-up, profile change, withdrawal) in the
     * caller's transaction. The member is both the actor and the target; there is no administrator.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordMemberAction(AuditAction action, User member) {
        save(member, null, action, String.valueOf(member.getId()));
    }

    private void save(User actor, AdminUser admin, AuditAction action, String targetId) {
        var request = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
        String ipAddress = request != null ? request.getRemoteAddr() : null;
        String userAgent = request != null ? request.getHeader(HttpHeaders.USER_AGENT) : null;
        repository.save(new AdminAccessLog(actor, admin, action.name(), action.httpMethod(), action.path(),
                action.targetType(), targetId, true, ipAddress, userAgent, "username=" + actor.getUsername()));
    }

    /**
     * Records a successful form sign-in (who, from where) in its own transaction; there is no business change to
     * join. {@code adminUserId} is {@code null} for a member.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginSuccess(Long userId, Long adminUserId, String ipAddress, String userAgent) {
        var user = entityManager.getReference(User.class, userId);
        var admin = adminUserId != null ? entityManager.getReference(AdminUser.class, adminUserId) : null;
        var action = AuditAction.LOGIN_SUCCESS;
        repository.save(new AdminAccessLog(user, admin, action.name(), action.httpMethod(), action.path(), null, null,
                true, ipAddress, userAgent, null));
    }

    /** Records an authentication or authorization failure in its own transaction, so it stays when the request fails. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSecurityFailure(AuditAction action, String path, String reason, String ipAddress, String userAgent) {
        repository.save(new AdminAccessLog(null, null, action.name(), null,
                path, null, null, false, ipAddress, userAgent, reason));
    }
}
