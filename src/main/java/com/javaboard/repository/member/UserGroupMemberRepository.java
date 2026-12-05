package com.javaboard.repository.member;

import com.javaboard.domain.member.UserGroupMember;
import com.javaboard.domain.member.UserGroupMemberId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface UserGroupMemberRepository extends JpaRepository<UserGroupMember, UserGroupMemberId> {

    /** Memberships of the given users with their groups loaded, in group order. */
    @EntityGraph(attributePaths = "group")
    List<UserGroupMember> findAllByUser_IdInOrderByGroup_IdAsc(Collection<Long> userIds);

    boolean existsByGroup_Id(Long groupId);

    /** The codes of the active groups a member belongs to (for access rules about groups). */
    @Query("select m.group.code from UserGroupMember m where m.user.id = :userId and m.group.isActive = true")
    List<String> findActiveGroupCodes(Long userId);

    /** Rows of {group id, member count} for groups that have members. */
    @Query("select m.group.id, count(m) from UserGroupMember m group by m.group.id")
    List<Object[]> countMembersByGroup();
}
