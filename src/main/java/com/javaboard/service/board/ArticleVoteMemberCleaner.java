package com.javaboard.service.board;

import com.javaboard.domain.board.ArticleVote;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's votes go, and the posts' counts are lowered to match. */
@Component
public class ArticleVoteMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public ArticleVoteMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(ArticleVote.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update Article a set a.recommendCount = a.recommendCount - 1 "
                + "where a.id in (select v.id.articleId from ArticleVote v where v.id.userId = :id "
                + "and v.voteType = com.javaboard.domain.board.VoteType.UP)");
        MemberDataCleaner.execute(entityManager, userId, "update Article a set a.disrecommendCount = a.disrecommendCount - 1 "
                + "where a.id in (select v.id.articleId from ArticleVote v where v.id.userId = :id "
                + "and v.voteType = com.javaboard.domain.board.VoteType.DOWN)");
        MemberDataCleaner.execute(entityManager, userId, "delete from ArticleVote v where v.id.userId = :id");
    }
}
