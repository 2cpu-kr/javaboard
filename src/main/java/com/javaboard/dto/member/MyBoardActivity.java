package com.javaboard.dto.member;

import com.javaboard.dto.board.PostLinks;

import com.javaboard.dto.common.PageNavigation;

import java.util.ArrayList;
import java.util.List;

/**
 * The member's own posts or comments ({@code /my/articles}, {@code /my/comments}) or the posts they scrapped
 * ({@code /my/scraps}) on the boards they may read: the
 * board shown ({@code null} for all), counts per board, one page of rows and the page links.
 */
public record MyBoardActivity(Filter filter, long total, List<Tab> tabs, List<Row> rows, PageNavigation navigation) {

    public static final MyBoardActivity EMPTY = new MyBoardActivity(new Filter(null), 0, List.of(), List.of(),
            PageNavigation.of(1, 0));

    /** One board and how many of the member's posts or comments are on it. */
    public record Tab(Long boardId, String name, long count) {
    }

    /**
     * A post (no {@code commentId} or {@code text}) or a comment (its text, under the post's title); {@code comments}
     * and {@code views} are the post's, for posts. A scrap carries its {@code scrapId} and the time it was scrapped.
     */
    public record Row(String boardCode, String boardName, Long articleId, Long commentId, String title, String text,
                      String date, int comments, int views, Long scrapId) {

        /** The post's address, at the comment for a comment. */
        public String path() {
            return commentId == null ? PostLinks.post(boardCode, articleId)
                    : PostLinks.comment(boardCode, articleId, commentId);
        }
    }

    /** The board chosen ({@code null} for all), kept on the page links ({@code fragments/board :: pagination}). */
    public record Filter(Long board) {

        public Filter onBoard(Long boardId) {
            return new Filter(boardId);
        }

        public String link(int page) {
            var parts = new ArrayList<String>();
            if (board != null) {
                parts.add("board=" + board);
            }
            if (page > 1) {
                parts.add("page=" + page);
            }
            return parts.isEmpty() ? "" : "?" + String.join("&", parts);
        }
    }
}
