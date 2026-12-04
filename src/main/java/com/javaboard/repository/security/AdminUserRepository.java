package com.javaboard.repository.security;

import com.javaboard.domain.security.AdminRole;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.security.AdminUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    Optional<AdminUser> findByUser_Id(Long userId);

    /** Admin accounts whose user is not in the given status (e.g. not WITHDRAWN), with the user loaded. */
    @EntityGraph(attributePaths = "user")
    List<AdminUser> findAllByUser_StatusNotOrderByIdAsc(MemberStatus userStatus);

    Optional<AdminUser> findByIdAndUser_Id(Long id, Long userId);

    boolean existsByIdAndUser_IdAndIsActiveTrueAndUser_StatusAndAdminRoleIn(
            Long id, Long userId, MemberStatus userStatus, Collection<AdminRole> adminRoles);
}
