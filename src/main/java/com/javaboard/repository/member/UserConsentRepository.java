package com.javaboard.repository.member;

import com.javaboard.domain.member.UserConsent;
import com.javaboard.domain.member.UserConsentId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserConsentRepository extends JpaRepository<UserConsent, UserConsentId> {

    @Query("SELECT c FROM UserConsent c WHERE c.user.id = :userId")
    List<UserConsent> findByUserId(@Param("userId") Long userId);
}
