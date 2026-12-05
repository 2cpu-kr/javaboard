package com.javaboard.dto.board;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The post form (new post, reply, edit). {@code notice} counts only for board managers on a first post. */
public class ArticleForm {

    @NotBlank(message = "제목을 입력하세요.")
    @Size(max = 200, message = "제목은 200자 이하로 입력하세요.")
    private String title;

    @NotBlank(message = "내용을 입력하세요.")
    @Size(max = 20000, message = "내용은 20,000자 이하로 입력하세요.")
    private String content;

    private boolean notice;

    public ArticleForm() {
    }

    public ArticleForm(String title, String content, boolean notice) {
        this.title = title;
        this.content = content;
        this.notice = notice;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title == null ? null : title.strip(); }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content == null ? null : content.stripTrailing(); }
    public boolean isNotice() { return notice; }
    public void setNotice(boolean notice) { this.notice = notice; }
}
