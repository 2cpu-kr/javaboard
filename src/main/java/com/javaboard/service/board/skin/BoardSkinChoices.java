package com.javaboard.service.board.skin;

import com.javaboard.domain.board.BoardSettings;
import org.springframework.stereotype.Component;

/** Checks the skins chosen for a board (list and latest posts) before it is saved. */
@Component
public class BoardSkinChoices {

    private final BoardSkins skins;
    private final LatestSkins latestSkins;

    public BoardSkinChoices(BoardSkins skins, LatestSkins latestSkins) {
        this.skins = skins;
        this.latestSkins = latestSkins;
    }

    /**
     * 400 on {@code skin} or {@code latestSkin} when the code has no such skin, or on the setting the chosen skin cannot
     * run with ({@link BoardSkin#requireSettings}).
     */
    public void require(BoardSettings settings) {
        skins.require(settings.skin());
        skins.of(settings.skin()).requireSettings(settings);
        latestSkins.require(settings.latestSkin());
    }
}
