package com.javaboard.service.app;

import com.javaboard.domain.app.AppSession;
import com.javaboard.domain.app.AppSignInCode;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's app sign-ins and waiting SNS sign-in codes are deleted with them. */
@Component
public class AppSessionMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public AppSessionMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(AppSession.class, AppSignInCode.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "delete from AppSession s where s.userId = :id",
                "delete from AppSignInCode c where c.userId = :id");
    }
}
