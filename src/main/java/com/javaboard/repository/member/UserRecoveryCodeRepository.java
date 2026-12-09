package com.javaboard.repository.member;

import com.javaboard.domain.member.UserRecoveryCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRecoveryCodeRepository extends JpaRepository<UserRecoveryCode, Long> {

    /** An unused code of the user, locked so two requests cannot both use it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserRecoveryCode> findByUserIdAndCodeHashAndUsedAtIsNull(Long userId, String codeHash);

    long countByUserIdAndUsedAtIsNull(Long userId);

    @Modifying
    @Query("delete from UserRecoveryCode c where c.userId = :userId")
    void deleteByUser(Long userId);
}
