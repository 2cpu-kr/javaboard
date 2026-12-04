package com.javaboard.service.settings;

import java.util.Optional;
import java.util.function.Function;

/**
 * A setting the application knows: its key, value type, seeded default and description, and how a saved value is
 * checked. {@code normalizer} returns the value to store (e.g. trimmed or in its standard form), or empty when the
 * value is not allowed; saving it then fails with {@code invalidMessage}.
 */
public record SiteSettingDefinition(String key, String valueType, String defaultValue, String description,
                                    Function<String, Optional<String>> normalizer, String invalidMessage) {

    /** Free text: any value is stored as given. */
    public static SiteSettingDefinition text(String key, String defaultValue, String description) {
        return new SiteSettingDefinition(key, "STRING", defaultValue, description, Optional::ofNullable, null);
    }

    /** {@code true} or {@code false}, in any case; stored in lower case. */
    public static SiteSettingDefinition bool(String key, boolean defaultValue, String description) {
        return new SiteSettingDefinition(key, "BOOLEAN", String.valueOf(defaultValue), description,
                value -> Optional.ofNullable(value).map(String::strip).map(String::toLowerCase)
                        .filter(candidate -> candidate.equals("true") || candidate.equals("false")),
                "true 또는 false만 입력할 수 있습니다.");
    }

    public Optional<String> normalize(String value) {
        return normalizer.apply(value);
    }
}
