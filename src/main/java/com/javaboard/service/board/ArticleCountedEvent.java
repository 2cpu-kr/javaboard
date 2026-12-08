package com.javaboard.service.board;

/**
 * A post's views or votes changed, published in that transaction (e.g. popular posts check the post once it commits).
 */
public record ArticleCountedEvent(Long articleId) {
}
