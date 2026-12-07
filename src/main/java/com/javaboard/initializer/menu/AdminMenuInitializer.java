package com.javaboard.initializer.menu;

import com.javaboard.service.admin.menu.AdminMenuPlacement;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Gives every declared admin menu a place in the sidebar at startup ({@link AdminMenuPlacement#placeMissing}). */
@Component
public class AdminMenuInitializer implements ApplicationRunner {

    private final AdminMenuPlacement placement;

    public AdminMenuInitializer(AdminMenuPlacement placement) {
        this.placement = placement;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        placement.placeMissing();
    }
}
