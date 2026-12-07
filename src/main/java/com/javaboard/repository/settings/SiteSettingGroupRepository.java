package com.javaboard.repository.settings;

import com.javaboard.domain.settings.SiteSettingGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SiteSettingGroupRepository extends JpaRepository<SiteSettingGroup, Long> {

    List<SiteSettingGroup> findAllByOrderBySortOrderAscIdAsc();

    Optional<SiteSettingGroup> findByName(String name);

    boolean existsByName(String name);
}
