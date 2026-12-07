package com.javaboard.service.board;

import com.javaboard.domain.board.Board;

import java.util.Collection;
import java.util.Map;

/**
 * Where a post's picture for a picture list may come from (attachments, web editor images...). Each module that
 * keeps pictures of posts provides one bean; {@link ArticleThumbnails} asks them in
 * {@link org.springframework.core.annotation.Order} order and keeps the first answer per post.
 */
public interface ArticleThumbnailSource {

    /** The address of the first picture of each of these posts of the board that has one; one query for all. */
    Map<Long, String> firstPictures(Board board, Collection<Long> articleIds);
}
