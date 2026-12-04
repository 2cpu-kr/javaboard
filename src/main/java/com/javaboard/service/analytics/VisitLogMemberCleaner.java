package com.javaboard.service.analytics;

import com.javaboard.domain.analytics.VisitLog;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** Visit logs feed the statistics, so they are kept with the member link cleared. */
@Component
public class VisitLogMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public VisitLogMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(VisitLog.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update VisitLog v set v.user = null where v.user.id = :id");
    }
}
