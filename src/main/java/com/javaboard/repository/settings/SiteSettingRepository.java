package com.javaboard.repository.settings;

import com.javaboard.domain.settings.SiteSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiteSettingRepository extends JpaRepository<SiteSetting, String> {
}
