package com.javaboard.service.board;

import com.javaboard.domain.board.ArticleScrap;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's scraps go (their own posts stay, so other members' scraps of them stay too). */
@Component
public class ArticleScrapMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public ArticleScrapMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(ArticleScrap.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "delete from ArticleScrap s where s.userId = :id");
    }
}
