package com.javaboard.repository.app;

import com.javaboard.domain.app.AppSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AppSessionRepository extends JpaRepository<AppSession, Long> {

    Optional<AppSession> findByAccessTokenHash(String accessTokenHash);

    /** Locked, so two refreshes with the same token cannot both pass. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AppSession> findByRefreshTokenHash(String refreshTokenHash);

    /** Sign-ins whose refresh token ran out; the app must sign in again anyway. */
    /** The member's devices that take app push. */
    List<AppSession> findByUserIdAndPushTokenIsNotNull(Long userId);

    /** Takes a push token off every sign-in (the device signed in again, or Firebase says it is gone). */
    @Modifying
    @Query("update AppSession s set s.pushToken = null where s.pushToken = :token")
    int clearPushToken(@Param("token") String token);

    @Modifying
    @Query("delete from AppSession s where s.refreshExpiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
