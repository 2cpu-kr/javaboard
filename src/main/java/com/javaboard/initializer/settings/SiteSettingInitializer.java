package com.javaboard.initializer.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.SiteSettingRegistry;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds every setting in {@link SiteSettingRegistry} that is missing; existing rows are never changed. */
@Component
public class SiteSettingInitializer implements ApplicationRunner {

    private final SiteSettingRepository repository;
    private final SiteSettingRegistry registry;
    private final EntityManager entityManager;

    public SiteSettingInitializer(SiteSettingRepository repository, SiteSettingRegistry registry,
                                  EntityManager entityManager) {
        this.repository = repository;
        this.registry = registry;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (var definition : registry.all()) {
            if (!repository.existsById(definition.key())) {
                // The key is assigned; persist explicitly so seeding never merges into an existing row.
                entityManager.persist(new SiteSetting(definition.key(), definition.defaultValue(),
                        definition.valueType(), definition.description()));
            }
        }
    }
}
