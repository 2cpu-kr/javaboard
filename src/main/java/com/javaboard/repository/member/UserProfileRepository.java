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

    /** Profiles with these exact nicknames whose accounts are ACTIVE members (not administrators). */
    @Query("select p from UserProfile p join fetch p.user u where p.nickname in :nicknames "
            + "and u.status = com.javaboard.domain.member.MemberStatus.ACTIVE "
            + "and not exists (select a.id from AdminUser a where a.user = u)")
    List<UserProfile> findActiveMembersByNickname(Collection<String> nicknames);

    /** Nickname, account status, member level and whether the account is an administrator's, per user id. */
    @Query("select p.userId, p.nickname, u.status, u.memberLevel, "
            + "(select count(a.id) from AdminUser a where a.user = u) from UserProfile p join p.user u "
            + "where p.userId in :userIds")
    List<Object[]> findNicknames(Collection<Long> userIds);
}
