package com.javaboard.repository.member;

import com.javaboard.domain.member.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    boolean existsByEmail(String email);

    Optional<UserProfile> findByEmail(String email);

    boolean existsByNickname(String nickname);

    Optional<UserProfile> findByNickname(String nickname);

    /** Nickname and account status per user id. */
    @Query("select p.userId, p.nickname, p.user.status from UserProfile p where p.userId in :userIds")
    List<Object[]> findNicknames(Collection<Long> userIds);
}
