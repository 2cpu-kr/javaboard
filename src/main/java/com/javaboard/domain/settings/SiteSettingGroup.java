package com.javaboard.domain.settings;

import com.javaboard.domain.common.OrderedGroup;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A group of settings on the settings screen (V27 {@code site_setting_groups}), named and ordered by administrators. */
@Entity
@Table(name = "site_setting_groups")
public class SiteSettingGroup extends OrderedGroup {

    protected SiteSettingGroup() {
    }

    public SiteSettingGroup(String name, int sortOrder) {
        super(name, sortOrder);
    }
}
