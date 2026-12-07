package com.javaboard.service.attachment;

import com.javaboard.domain.board.Board;
import com.javaboard.repository.attachment.ArticleAttachmentRepository;
import com.javaboard.service.board.ArticleThumbnailSource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** A post's first image attachment (in file order), shown through its image address (the smaller copy when there is one). */
@Component
@Order(10)
class AttachmentThumbnails implements ArticleThumbnailSource {

    private final ArticleAttachmentRepository attachments;

    AttachmentThumbnails(ArticleAttachmentRepository attachments) {
        this.attachments = attachments;
    }

    @Override
    public Map<Long, String> firstPictures(Board board, Collection<Long> articleIds) {
        var pictures = new HashMap<Long, String>();
        if (!articleIds.isEmpty()) {
            for (var file : attachments.findImagesOf(board.getId(), articleIds)) {
                pictures.putIfAbsent(file.getArticleId(),
                        "/boards/" + board.getCode() + "/" + file.getArticleId() + "/files/" + file.getId() + "/image");
            }
        }
        return pictures;
    }
}
