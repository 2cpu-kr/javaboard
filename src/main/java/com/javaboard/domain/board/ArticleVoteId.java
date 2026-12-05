package com.javaboard.domain.board;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

/** The key of {@link ArticleVote}: post and member. */
@Embeddable
public class ArticleVoteId implements Serializable {

    @Column(name = "article_id", nullable = false)
    private Long articleId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    protected ArticleVoteId() {
    }

    public ArticleVoteId(Long articleId, Long userId) {
        this.articleId = articleId;
        this.userId = userId;
    }

    public Long getArticleId() { return articleId; }
    public Long getUserId() { return userId; }

    @Override
    public boolean equals(Object other) {
        return other instanceof ArticleVoteId that && Objects.equals(articleId, that.articleId)
                && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(articleId, userId);
    }
}
