package com.javaboard.dto.board;

import java.util.List;

/**
 * The comments shown under a post.
 *
 * @param count comments that are not deleted
 */
public record ArticleComments(List<CommentView> items, int count) {
}
