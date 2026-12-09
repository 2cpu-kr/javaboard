package com.javaboard.service.settings;

/**
 * Implemented by beans whose system setting may only take some values when something else is ready (e.g. OTP required
 * only once the key is set and the administrator has OTP). {@link SiteSettingService} asks every implementation before
 * saving a known setting, after the value was put in its standard form; refuse with a {@code BusinessException}.
 */
public interface SiteSettingChangeCheck {

    void check(String key, String value);
}
