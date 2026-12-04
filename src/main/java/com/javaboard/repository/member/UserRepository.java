package com.javaboard.repository.member;

import com.javaboard.domain.member.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    /** Only the password hash, for the per-request session check. */
    @Query("select u.passwordHash from User u where u.id = :id")
    Optional<String> findPasswordHashById(@Param("id") Long id);

    /** The password hash while the user may still sign in (ACTIVE); empty once blocked, withdrawn or deleted. */
    @Query("select u.passwordHash from User u where u.id = :id and u.status = 'ACTIVE'")
    Optional<String> findActivePasswordHashById(@Param("id") Long id);

    /** Users that are not administrators (no {@code admin_users} row) and whose status is not the given one. */
    @Query(value = "select u from User u where u.status <> :status and not exists (select 1 from AdminUser a where a.user = u)",
            countQuery = "select count(u) from User u where u.status <> :status and not exists (select 1 from AdminUser a where a.user = u)")
    Page<User> findMembersWithStatusNot(@Param("status") String status, Pageable pageable);

    /** Users that are not administrators (no {@code admin_users} row) and have the given status. */
    @Query(value = "select u from User u where u.status = :status and not exists (select 1 from AdminUser a where a.user = u)",
            countQuery = "select count(u) from User u where u.status = :status and not exists (select 1 from AdminUser a where a.user = u)")
    Page<User> findMembersWithStatus(@Param("status") String status, Pageable pageable);
}
