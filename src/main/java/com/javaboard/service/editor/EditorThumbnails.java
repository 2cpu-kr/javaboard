package com.javaboard.service.editor;

import com.javaboard.domain.board.Board;
import com.javaboard.repository.editor.EditorImageRepository;
import com.javaboard.service.board.ArticleThumbnailSource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** A post's first web editor image (the first uploaded), for posts without an image attachment. */
@Component
@Order(20)
class EditorThumbnails implements ArticleThumbnailSource {

    private final EditorImageRepository images;

    EditorThumbnails(EditorImageRepository images) {
        this.images = images;
    }

    @Override
    public Map<Long, String> firstPictures(Board board, Collection<Long> articleIds) {
        var pictures = new HashMap<Long, String>();
        if (!articleIds.isEmpty()) {
            for (var image : images.findByBoardIdAndArticleIdInOrderByIdAsc(board.getId(), articleIds)) {
                pictures.putIfAbsent(image.getArticleId(), EditorImageService.url(board.getCode(), image.getId()));
            }
        }
        return pictures;
    }
}
