package com.javaboard.service.settings;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Every known setting, from all {@link SiteSettingDefinitions} beans. Keys must be unique. */
@Component
public class SiteSettingRegistry {

    private final Map<String, SiteSettingDefinition> definitions;

    public SiteSettingRegistry(List<SiteSettingDefinitions> owners) {
        this.definitions = owners.stream().flatMap(owner -> owner.siteSettings().stream())
                .collect(Collectors.toUnmodifiableMap(SiteSettingDefinition::key, Function.identity(), (first, second) -> {
                    throw new IllegalStateException("Site setting defined twice: " + first.key());
                }));
    }

    public Optional<SiteSettingDefinition> find(String key) {
        return Optional.ofNullable(definitions.get(key));
    }

    public Collection<SiteSettingDefinition> all() {
        return definitions.values();
    }
}
