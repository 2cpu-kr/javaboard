package com.javaboard.repository.member;

import com.javaboard.domain.member.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    boolean existsByEmail(String email);

    boolean existsByNickname(String nickname);
}
