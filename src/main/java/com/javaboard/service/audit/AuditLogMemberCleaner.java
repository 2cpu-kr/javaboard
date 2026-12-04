package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** Audit logs outlive a purged member: they are kept with the member link cleared. */
@Component
public class AuditLogMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public AuditLogMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(AdminAccessLog.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update AdminAccessLog l set l.user = null where l.user.id = :id");
    }
}
