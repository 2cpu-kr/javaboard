package com.javaboard.service.board.skin;

import com.javaboard.domain.board.Article;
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
     * The fields the post form of this board shows and the server checks; {@link #fields()} unless the skin leaves
     * some out or narrows them for the board (a Q&A board's reward only while points are on, within the board's
     * settings). Always among {@link #fields()}.
     */
    default List<SkinField> fields(Board board) {
        return fields();
    }

    /**
     * The settings this skin keeps per board ({@code boards.skin_options}), set by administrators in the board's 스킨
     * 설정 dialog and read with {@link SkinOptionValues#read}; a skin needing a per-board value declares it here rather
     * than adding a board column. Empty for none (the dialog's button is not shown).
     */
    default List<SkinOption> options() {
        return List.of();
    }

    /** This board's values of {@link #options()}. */
    default SkinOptionValues optionValues(Board board) {
        return SkinOptionValues.read(options(), board.getSkinOptions());
    }

    /** What {@link #commentFragment()} needs on a post's page (e.g. the chosen answer); added to the page's model. */
    default Map<String, Object> postExtras(Board board, Article article, Long viewerId) {
        return Map.of();
    }

    /**
     * A fragment drawn under each comment on a post's page (a Q&A board's 채택 button and mark), with {@code comment}
     * (CommentView) and {@code postUrl}; {@code null} for none.
     */
    default String commentFragment() {
        return null;
    }

    /**
     * Board dialog fields set when administrators pick this skin, as {@code name=value} pairs separated by spaces
     * (e.g. {@code listScope=OWN useReport=false}); they can still change them before saving. Empty for none.
     */
    default String suggestedSettings() {
        return "";
    }
}
