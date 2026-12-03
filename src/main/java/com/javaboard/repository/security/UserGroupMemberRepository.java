package com.javaboard.repository.security;

import com.javaboard.domain.security.UserGroupMember;
import com.javaboard.domain.security.UserGroupMemberId;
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

    /** Rows of {group id, member count} for groups that have members. */
    @Query("select m.group.id, count(m) from UserGroupMember m group by m.group.id")
    List<Object[]> countMembersByGroup();
}
