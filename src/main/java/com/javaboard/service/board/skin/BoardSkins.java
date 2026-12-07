package com.javaboard.service.board.skin;

import com.javaboard.domain.board.BoardSettings;
import org.springframework.stereotype.Component;

import java.util.List;

/** Every {@link BoardSkin} bean (list skins, {@code boards.skin}). */
@Component
public class BoardSkins extends SkinRegistry<BoardSkin> {

    public BoardSkins(List<BoardSkin> skins) {
        super(skins, BoardSettings.DEFAULT_SKIN, "skin", "스킨을 다시 고르세요.");
    }
}
