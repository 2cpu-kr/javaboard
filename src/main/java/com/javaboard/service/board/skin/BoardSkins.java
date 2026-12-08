package com.javaboard.service.board.skin;

import com.javaboard.domain.board.BoardSettings;
import org.springframework.stereotype.Component;

import java.util.List;

/** Every {@link BoardSkin} bean (list skins, {@code boards.skin}); each skin's fields use distinct names and columns. */
@Component
public class BoardSkins extends SkinRegistry<BoardSkin> {

    public BoardSkins(List<BoardSkin> skins) {
        super(skins, BoardSettings.DEFAULT_SKIN, "skin", "스킨을 다시 고르세요.");
        skins.forEach(BoardSkins::requireDistinctFields);
    }

    /** A skin's fields need their own names and columns; a mistake stops startup instead of mixing values. */
    private static void requireDistinctFields(BoardSkin skin) {
        var fields = skin.fields();
        if (fields.stream().map(SkinField::name).distinct().count() != fields.size()
                || fields.stream().map(SkinField::column).distinct().count() != fields.size()) {
            throw new IllegalStateException("Skin " + skin.id() + " uses a field name or spare column twice");
        }
    }
}
