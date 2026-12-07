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

    /** 400 on {@code skin} or {@code latestSkin} when the code has no such skin. */
    public void require(BoardSettings settings) {
        skins.require(settings.skin());
        latestSkins.require(settings.latestSkin());
    }
}
