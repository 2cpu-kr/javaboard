package com.javaboard.repository.app;

import com.javaboard.domain.app.AppSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface AppSessionRepository extends JpaRepository<AppSession, Long> {

    Optional<AppSession> findByAccessTokenHash(String accessTokenHash);

    /** Locked, so two refreshes with the same token cannot both pass. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AppSession> findByRefreshTokenHash(String refreshTokenHash);

    /** Sign-ins whose refresh token ran out; the app must sign in again anyway. */
    @Modifying
    @Query("delete from AppSession s where s.refreshExpiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
