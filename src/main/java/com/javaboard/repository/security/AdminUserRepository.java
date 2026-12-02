package com.javaboard.repository.security;

import com.javaboard.domain.security.AdminUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {

    Optional<AdminUser> findByUser_Id(Long userId);

    Optional<AdminUser> findByIdAndUser_Id(Long id, Long userId);

    boolean existsByIdAndUser_IdAndIsActiveTrueAndUser_StatusAndAdminRoleIn(
            Long id, Long userId, String userStatus, Collection<String> adminRoles);
}
