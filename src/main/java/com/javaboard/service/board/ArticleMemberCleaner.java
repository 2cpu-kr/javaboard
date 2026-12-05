package com.javaboard.service.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.ArticleComment;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** Posts and comments outlive a purged member: they stay with the author cleared and are shown as "탈퇴한 회원". */
@Component
public class ArticleMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public ArticleMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(Article.class, ArticleComment.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update Article a set a.author = null where a.author.id = :id");
        MemberDataCleaner.execute(entityManager, userId, "update ArticleComment c set c.author = null where c.author.id = :id");
    }
}
