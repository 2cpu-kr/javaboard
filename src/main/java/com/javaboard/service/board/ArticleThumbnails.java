package com.javaboard.service.board;

import com.javaboard.domain.board.Board;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Each post's picture for a picture list, from the {@link ArticleThumbnailSource} beans in order. */
@Component
public class ArticleThumbnails {

    private final List<ArticleThumbnailSource> sources;

    public ArticleThumbnails(List<ArticleThumbnailSource> sources) {
        this.sources = List.copyOf(sources);
    }

    /** Post id → picture address, for the posts that have a picture. */
    @Transactional(readOnly = true)
    public Map<Long, String> of(Board board, Collection<Long> articleIds) {
        var pictures = new HashMap<Long, String>();
        for (var source : sources) {
            var missing = articleIds.stream().filter(id -> !pictures.containsKey(id)).toList();
            if (missing.isEmpty()) {
                break;
            }
            source.firstPictures(board, missing).forEach(pictures::putIfAbsent);
        }
        return pictures;
    }
}
