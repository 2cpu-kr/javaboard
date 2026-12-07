package com.javaboard.service.attendance;

import com.javaboard.domain.attendance.AttendanceCheck;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's attendance and greetings are deleted with them. */
@Component
public class AttendanceMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public AttendanceMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(AttendanceCheck.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "delete from AttendanceCheck c where c.user.id = :id");
    }
}
