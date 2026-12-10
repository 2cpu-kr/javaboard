package com.javaboard.dto.app;

import com.javaboard.dto.board.ArticleForm;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * A post from the app: the web form's fields without files (checked as {@link ArticleForm} is). {@code content} is
 * plain text; on a web editor board the site makes its paragraphs.
 */
@Schema(description = "앱 글쓰기·수정 요청")
public record AppArticleRequest(
        @Schema(description = "제목(한 줄, 200자 이하)") String title,
        @Schema(description = "본문(일반 텍스트, 20,000자 이하)") String content,
        @Schema(description = "비밀글(작성자가 고를 수 있는 게시판에서만)") Boolean secret,
        @Schema(description = "공지(게시판 관리자, 첫 글에서만)") Boolean notice,
        @Schema(description = "게시판 스킨의 칸(예: price)") Map<String, String> extras) {

    public ArticleForm toForm() {
        var form = new ArticleForm();
        form.setTitle(title);
        form.setContent(content);
        form.setSecret(Boolean.TRUE.equals(secret));
        form.setNotice(Boolean.TRUE.equals(notice));
        form.setExtras(extras);
        return form;
    }
}
