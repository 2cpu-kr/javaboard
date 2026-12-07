package com.javaboard.repository.menu;

import com.javaboard.domain.menu.AdminMenuPosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AdminMenuPositionRepository extends JpaRepository<AdminMenuPosition, String> {

    /** The menus in a group ({@code null} = above every group) in their order. */
    @Query("SELECT p FROM AdminMenuPosition p WHERE (:groupId IS NULL AND p.groupId IS NULL) OR p.groupId = :groupId "
            + "ORDER BY p.sortOrder, p.menuKey")
    List<AdminMenuPosition> findInGroup(@Param("groupId") Long groupId);
}
