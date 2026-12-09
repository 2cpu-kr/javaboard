package com.javaboard.service.errorlog;

import com.javaboard.domain.errorlog.ServerError;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** The server error records stay after a member is purged, without the member. */
@Component
public class ServerErrorMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public ServerErrorMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(ServerError.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update ServerError e set e.userId = null where e.userId = :id");
    }
}
