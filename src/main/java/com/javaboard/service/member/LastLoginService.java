package com.javaboard.service.member;

import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Keeps {@code users.last_login_at} and {@code users.last_login_ip} up to date for the admin lists. */
@Service
public class LastLoginService {

    private final EntityManager entityManager;
    private final ApplicationEventPublisher events;

    public LastLoginService(EntityManager entityManager, ApplicationEventPublisher events) {
        this.entityManager = entityManager;
        this.events = events;
    }

    /**
     * Records a successful sign-in. A direct update, so it does not touch {@code updated_at}:
     * signing in is not a change to the account. Publishes {@link MemberSignedInEvent} (members and administrators).
     */
    @Transactional
    public void record(Long userId, String ipAddress) {
        entityManager.createQuery("update User u set u.lastLoginAt = :now, u.lastLoginIp = :ip where u.id = :id")
                .setParameter("now", Instant.now())
                .setParameter("ip", ipAddress)
                .setParameter("id", userId)
                .executeUpdate();
        events.publishEvent(new MemberSignedInEvent(userId));
    }
}
