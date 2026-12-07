package com.javaboard.controller.member;

import com.javaboard.controller.support.PublicImageResponses;
import com.javaboard.service.member.level.LevelIconStore;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Member level icons, open to everyone (shown next to nicknames). */
@Hidden
@RestController
public class LevelIconController {

    private final LevelIconStore icons;

    public LevelIconController(LevelIconStore icons) {
        this.icons = icons;
    }

    @GetMapping(LevelIconStore.URL_PREFIX + "{name}")
    public ResponseEntity<Resource> icon(@PathVariable String name) {
        return PublicImageResponses.of(icons, name);
    }
}
