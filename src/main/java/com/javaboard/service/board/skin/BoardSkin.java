package com.javaboard.service.board.skin;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.ArticleListView;
import com.javaboard.dto.board.BoardPermissions;

import java.util.List;
import java.util.Map;

/**
 * One built-in look of a board's list (스킨), chosen per board by administrators. Each skin is a bean with a template
 * fragment; a new skin is one of these beans and its fragment, nothing else changes. Skins change how the list looks
 * and may keep values of their own per post ({@link #fields()}): permissions, points and every other rule stay the
 * same. Skins are code, never uploaded.
 */
public interface BoardSkin extends Skin {

    /** The fragment that draws the list body inside {@code board/list.html}, e.g. {@code board/skins/basic :: list}. */
    String listFragment();

    /** What the fragment needs besides the list (e.g. pictures); added to the page's model. */
    default Map<String, Object> listExtras(Board board, ArticleListView list, BoardPermissions permissions) {
        return Map.of();
    }

    /**
     * Whether posts have pages of their own (reading, the write and edit forms). A skin without them (한줄 게시판)
     * writes, edits and deletes posts in its list; links to a post open the list at it.
     */
    default boolean postPages() {
        return true;
    }

    /**
     * The values this skin keeps for each post (e.g. a price), each in a spare column of the post, shown on the post
     * form and the post page and checked by the server ({@link SkinFields}). A skin that needs a value uses these
     * columns first and adds a column only for what they cannot hold (docs/FEATURES.md "Skin fields"). Empty for none.
     */
    default List<SkinField> fields() {
        return List.of();
    }

    /**
     * Board dialog fields set when administrators pick this skin, as {@code name=value} pairs separated by spaces
     * (e.g. {@code listScope=OWN useReport=false}); they can still change them before saving. Empty for none.
     */
    default String suggestedSettings() {
        return "";
    }
}
