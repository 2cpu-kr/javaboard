package com.javaboard.service.board.skin;

import com.javaboard.domain.board.BoardSettings;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** The text list: number, title, author, date, views (and votes). */
@Component
@Order(10)
class BasicBoardSkin implements BoardSkin {

    @Override
    public String id() {
        return BoardSettings.DEFAULT_SKIN;
    }

    @Override
    public String label() {
        return "기본";
    }

    @Override
    public String listFragment() {
        return "board/skins/basic :: list";
    }
}
