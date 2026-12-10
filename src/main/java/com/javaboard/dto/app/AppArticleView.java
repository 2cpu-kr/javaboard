package com.javaboard.dto.app;

import com.javaboard.dto.board.ArticleComments;
import com.javaboard.dto.board.ArticleView;
import com.javaboard.dto.board.BoardPermissions;
import com.javaboard.dto.attachment.PostAttachments;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One post as the app shows it. {@code article.contentHtml} is the HTML the site made for a web editor post (safe to
 * show); a text post has only {@code article.content}.
 */
@Schema(description = "글 보기: 글, 내 권한, 댓글, 첨부 파일")
public record AppArticleView(ArticleView article, BoardPermissions permissions, ArticleComments comments,
                             PostAttachments attachments) {
}
