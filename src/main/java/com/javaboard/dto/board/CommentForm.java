package com.javaboard.dto.board;

import com.javaboard.service.wordfilter.NoBannedWords;
import com.javaboard.dto.common.PlainText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The comment form under a post: a new comment, a reply ({@code parentId}) or an edit. */
public class CommentForm {

    public static final int MAX_LENGTH = 2000;

    @NotBlank(message = "댓글 내용을 입력하세요.")
    @Size(max = MAX_LENGTH, message = "댓글은 2,000자 이하로 입력하세요.")
    @PlainText(multiline = true, message = "댓글에 입력할 수 없는 문자(제어 문자)가 들어 있습니다.")
    @NoBannedWords
    private String content;

    private Long parentId;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content == null ? null : content.strip(); }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
}
