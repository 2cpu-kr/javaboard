package com.javaboard.service.board.skin;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.ArticleRow;

import java.util.List;
import java.util.Map;

/**
 * One built-in look of a board's home page widget (최신글 스킨), chosen per board apart from its list skin. Each skin
 * is a bean with a template fragment; a new one is a bean and its fragment, nothing else changes. Code only, never
 * uploaded.
 */
public interface LatestSkin extends Skin {

    /** The fragment that draws the widget body inside {@code index.html}, e.g. {@code board/latest/basic :: widget}. */
    String widgetFragment();

    /** How many of the newest posts the widget shows. */
    default int posts() {
        return 5;
    }

    /**
     * What the fragment needs besides the posts (e.g. pictures). {@code canRead} is whether the visitor may read the
     * board's posts, which picture addresses need.
     */
    default Map<String, Object> widgetExtras(Board board, List<ArticleRow> rows, boolean canRead) {
        return Map.of();
    }
}
