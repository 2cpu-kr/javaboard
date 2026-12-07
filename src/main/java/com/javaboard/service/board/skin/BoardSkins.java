package com.javaboard.service.board.skin;

import com.javaboard.domain.board.BoardSettings;
import com.javaboard.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

/** Every {@link BoardSkin} bean in {@link org.springframework.core.annotation.Order} order (the admin choice order). */
@Component
public class BoardSkins {

    private final List<BoardSkin> skins;
    private final BoardSkin basic;

    public BoardSkins(List<BoardSkin> skins) {
        this.skins = List.copyOf(skins);
        this.basic = skins.stream().filter(skin -> skin.id().equals(BoardSettings.DEFAULT_SKIN)).findFirst()
                .orElseThrow(() -> new IllegalStateException("No basic board skin"));
    }

    public List<BoardSkin> all() {
        return skins;
    }

    /** The skin with this id; the basic skin for an unknown one (e.g. a skin removed from the code). */
    public BoardSkin of(String id) {
        return skins.stream().filter(skin -> skin.id().equals(id)).findFirst().orElse(basic);
    }

    /** 400 on the {@code skin} field when no skin has this id. */
    public void require(String id) {
        if (skins.stream().noneMatch(skin -> skin.id().equals(id))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "skin", "스킨을 다시 고르세요.");
        }
    }
}
