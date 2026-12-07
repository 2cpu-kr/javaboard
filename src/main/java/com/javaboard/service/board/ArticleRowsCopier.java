package com.javaboard.service.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.ArticleComment;
import com.javaboard.repository.board.ArticleCommentRepository;
import com.javaboard.repository.board.ArticleVoteRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;

/** The board module's rows of a post copied onto its copy ({@link ArticleCopyService}): members' votes and comments. */
@Component
@Transactional(propagation = Propagation.MANDATORY)
class ArticleRowsCopier {

    private final ArticleCommentRepository comments;
    private final ArticleVoteRepository votes;

    ArticleRowsCopier(ArticleCommentRepository comments, ArticleVoteRepository votes) {
        this.comments = comments;
        this.votes = votes;
    }

    /** Votes with their times; comments in their order, each reply under the copy of its parent (parents come first). */
    void copy(Long sourceId, Article copy) {
        for (var vote : votes.findAllOf(sourceId)) {
            votes.save(vote.copyTo(copy.getBoard().getId(), copy.getId()));
        }
        var copies = new HashMap<Long, ArticleComment>();
        for (var comment : comments.findByArticle(sourceId)) {
            var parent = comment.getParentId() == null ? null : copies.get(comment.getParentId());
            copies.put(comment.getId(), comments.save(comment.copyTo(copy, parent)));
        }
    }
}
