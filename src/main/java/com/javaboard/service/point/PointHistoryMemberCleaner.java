package com.javaboard.service.point;

import com.javaboard.domain.point.PointHistory;
import com.javaboard.domain.point.PointOnce;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's point history (and what they got only once) is deleted with them. */
@Component
public class PointHistoryMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public PointHistoryMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(PointHistory.class, PointOnce.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "delete from PointHistory h where h.user.id = :id",
                "delete from PointOnce o where o.id.userId = :id");
    }
}
