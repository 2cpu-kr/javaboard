package com.javaboard.dto.board;

/** Addresses of posts and comments on the site. */
public final class PostLinks {

    private PostLinks() {
    }

    public static String post(String boardCode, Long articleId) {
        return "/boards/" + boardCode + "/" + articleId;
    }

    /** A comment: the post page that holds it ({@code ?comment=}, comments come in pages) scrolled to it. */
    public static String comment(String boardCode, Long articleId, Long commentId) {
        return post(boardCode, articleId) + "?comment=" + commentId + "#comment-" + commentId;
    }
}
