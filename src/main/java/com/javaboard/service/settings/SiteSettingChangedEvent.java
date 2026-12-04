package com.javaboard.service.settings;

/**
 * Published by {@link SiteSettingService} when a setting is saved. Listen with
 * {@code @TransactionalEventListener} (after commit), so a parallel request cannot cache the old value again in
 * between.
 */
public record SiteSettingChangedEvent(String key) {
}
