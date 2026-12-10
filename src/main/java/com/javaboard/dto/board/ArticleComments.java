package com.javaboard.dto.board;

import com.javaboard.dto.common.PageNavigation;

import java.util.List;

/**
 * One page of the comments shown under a post: comments (site setting {@code comment.page_size} of them) each with
 * all its replies.
 *
 * @param count comments that are not deleted, on every page
 * @param pages the comment pages ({@code current}, {@code total})
 */
public record ArticleComments(List<CommentView> items, int count, PageNavigation pages) {
}
