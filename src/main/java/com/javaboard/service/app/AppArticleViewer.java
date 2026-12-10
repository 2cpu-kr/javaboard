package com.javaboard.service.app;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.app.AppArticleView;
import com.javaboard.service.attachment.AttachmentQueryService;
import com.javaboard.service.board.ArticleQueryService;
import com.javaboard.service.board.ArticleReading;
import com.javaboard.dto.board.BoardPermissions;
import com.javaboard.service.board.CommentQueryService;
import org.springframework.stereotype.Component;

/**
 * One post for the app, opened under the web's rules ({@link ArticleReading}: secret posts, points, closed posts):
 * the post, the reader's permissions, the comments and the attachments, whose addresses are the app's
 * ({@code /api/v1/boards/...}, asked with the token). Views count once per app sign-in or address.
 */
@Component
public class AppArticleViewer {

    private final ArticleReading reading;
    private final ArticleQueryService articles;
    private final CommentQueryService comments;
    private final AttachmentQueryService attachments;
    private final AppArticleViews views;

    public AppArticleViewer(ArticleReading reading, ArticleQueryService articles, CommentQueryService comments,
                            AttachmentQueryService attachments, AppArticleViews views) {
        this.reading = reading;
        this.articles = articles;
        this.comments = comments;
        this.attachments = attachments;
        this.views = views;
    }

    /** {@code readerKey} tells readers apart for the view count (the app sign-in, or the address). */
    public AppArticleView view(Board board, Long id, Long viewerId, BoardPermissions permissions, String readerKey) {
        reading.open(board, id, viewerId, false, permissions);
        views.count(readerKey, id);
        return new AppArticleView(articles.view(board, id, viewerId, permissions), permissions,
                comments.of(board, id, viewerId, permissions.manage(), permissions),
                attachments.ofPost(board, id, "/api/v1/boards/" + board.getCode() + "/" + id, permissions));
    }
}
