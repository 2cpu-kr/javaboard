package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAuditLog;
import com.javaboard.domain.audit.BoardAuditLog;
import com.javaboard.domain.audit.MemberAuditLog;
import com.javaboard.domain.audit.SecurityAuditLog;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** Audit logs outlive a purged member: every audit table keeps its rows with the member link cleared. */
@Component
public class AuditLogMemberCleaner implements MemberDataCleaner {

    private static final List<Class<?>> LOGS =
            List.of(AdminAuditLog.class, MemberAuditLog.class, BoardAuditLog.class, SecurityAuditLog.class);

    private final EntityManager entityManager;

    public AuditLogMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return LOGS;
    }

    @Override
    public void clean(Long userId) {
        for (var log : LOGS) {
            MemberDataCleaner.execute(entityManager, userId,
                    "update " + log.getSimpleName() + " l set l.user = null where l.user.id = :id");
        }
    }
}
