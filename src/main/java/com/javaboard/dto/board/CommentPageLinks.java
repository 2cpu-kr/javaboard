package com.javaboard.dto.board;

/**
 * Links to the comment pages of a post that keep the list it was opened from ({@code page}, {@code field},
 * {@code q}); used with {@code fragments/board :: pagination} like a list search ({@link #link}).
 */
public record CommentPageLinks(ArticleSearch search, int listPage) {

    /** The query string and anchor of comment page {@code commentPage}. */
    public String link(int commentPage) {
        var list = search.link(listPage);
        var page = commentPage > 1 ? "cpage=" + commentPage : "";
        if (page.isEmpty()) {
            return list + "#comments";
        }
        return (list.isEmpty() ? "?" : list + "&") + page + "#comments";
    }
}
