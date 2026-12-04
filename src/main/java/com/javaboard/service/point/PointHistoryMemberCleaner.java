package com.javaboard.service.point;

import com.javaboard.domain.point.PointHistory;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's point history is deleted with them. */
@Component
public class PointHistoryMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public PointHistoryMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(PointHistory.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "delete from PointHistory h where h.user.id = :id");
    }
}
