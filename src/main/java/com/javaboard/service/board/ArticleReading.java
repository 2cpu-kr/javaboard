package com.javaboard.service.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.BoardPermissions;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Opening a post that the reader may READ: its page and its files go through here, so what other modules require
 * for reading ({@link ArticleOpeningEvent}, e.g. points) holds for both.
 */
@Service
public class ArticleReading {

    private final ArticleQueryService articles;
    private final ApplicationEventPublisher events;

    public ArticleReading(ArticleQueryService articles, ApplicationEventPublisher events) {
        this.articles = articles;
        this.events = events;
    }

    /**
     * @param readerId the member, or {@code null} for a visitor
     * @param staff    whether the reader is an administrator
     */
    @Transactional
    public Article open(Board board, Long id, Long readerId, boolean staff, BoardPermissions permissions) {
        BoardAccess.require(permissions.read(), "이 게시판의 글을 볼 권한이 없습니다.");
        var article = articles.findVisible(board, id, readerId, staff || permissions.manage());
        boolean exempt = staff || permissions.manage() || (readerId != null && article.isWrittenBy(readerId));
        events.publishEvent(new ArticleOpeningEvent(board.getId(), id, readerId, exempt));
        return article;
    }
}
