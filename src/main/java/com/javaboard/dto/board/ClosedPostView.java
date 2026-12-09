package com.javaboard.dto.board;

/**
 * A post whose content is closed to the viewer (e.g. a 구인 post past its deadline): only its title, author and time,
 * and the notice shown instead of the content.
 */
public record ClosedPostView(String title, String author, Integer authorLevel, String writtenAt, String notice) {

    public static ClosedPostView of(ArticleView post, String notice) {
        return new ClosedPostView(post.title(), post.author(), post.authorLevel(), post.writtenAt(), notice);
    }
}
