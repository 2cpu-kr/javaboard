package com.javaboard.repository.board;

import com.javaboard.domain.board.ArticleVote;
import com.javaboard.domain.board.ArticleVoteId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArticleVoteRepository extends JpaRepository<ArticleVote, ArticleVoteId> {

    @Query("select v from ArticleVote v where v.id.articleId = :articleId")
    List<ArticleVote> findAllOf(Long articleId);

    @Modifying
    @Query("delete from ArticleVote v where v.id.articleId = :articleId")
    void deleteAllOf(Long articleId);
}
