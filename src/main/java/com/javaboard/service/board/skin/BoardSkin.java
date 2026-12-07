package com.javaboard.service.board.skin;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.ArticleListView;
import com.javaboard.dto.board.BoardPermissions;

import java.util.Map;

/**
 * One built-in look of a board's list (스킨), chosen per board by administrators. Each skin is a bean with a template
 * fragment; a new skin is one of these beans and its fragment, nothing else changes. Skins only change how the list
 * looks: permissions, points and every other rule stay the same. Skins are code, never uploaded.
 */
public interface BoardSkin {

    /** Stored in {@code boards.skin}: lower case letters, digits and underscores. */
    String id();

    /** The name administrators choose it by. */
    String label();

    /** The fragment that draws the list body inside {@code board/list.html}, e.g. {@code board/skins/basic :: list}. */
    String listFragment();

    /** What the fragment needs besides the list (e.g. pictures); added to the page's model. */
    default Map<String, Object> listExtras(Board board, ArticleListView list, BoardPermissions permissions) {
        return Map.of();
    }
}
