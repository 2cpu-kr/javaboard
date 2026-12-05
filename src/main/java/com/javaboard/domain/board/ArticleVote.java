package com.javaboard.domain.board;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/** A member's vote on a post (V16 {@code article_votes}): who recommended or did not recommend it, and when. */
@Entity
@Table(name = "article_votes")
public class ArticleVote {

    @EmbeddedId
    private ArticleVoteId id;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote_type", nullable = false, length = 10)
    private VoteType voteType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ArticleVote() {
    }

    public ArticleVote(Long articleId, Long userId, VoteType voteType) {
        this.id = new ArticleVoteId(articleId, userId);
        this.voteType = voteType;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    /** Turned around: the time becomes the time of the new vote. */
    public void change(VoteType voteType) {
        this.voteType = voteType;
        this.createdAt = Instant.now();
    }

    public Long getArticleId() { return id.getArticleId(); }
    public Long getUserId() { return id.getUserId(); }
    public VoteType getVoteType() { return voteType; }
    public Instant getCreatedAt() { return createdAt; }
}
