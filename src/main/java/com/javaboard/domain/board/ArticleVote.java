package com.javaboard.domain.board;

import org.hibernate.annotations.PartitionKey;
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

    /** The post's board (V25): the tables of posts are partitioned by board on PostgreSQL. */
    @PartitionKey
    @Column(name = "board_id", nullable = false, updatable = false)
    private Long boardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote_type", nullable = false, length = 10)
    private VoteType voteType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ArticleVote() {
    }

    public ArticleVote(Long boardId, Long articleId, Long userId, VoteType voteType) {
        this.id = new ArticleVoteId(articleId, userId);
        this.boardId = boardId;
        this.voteType = voteType;
    }

    /** The same member's vote on a copy of the post, kept with its time. */
    public ArticleVote copyTo(Long boardId, Long articleId) {
        var copy = new ArticleVote(boardId, articleId, id.getUserId(), voteType);
        copy.createdAt = createdAt;
        return copy;
    }

    /** Now, unless it is a copy keeping the original's time. */
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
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
