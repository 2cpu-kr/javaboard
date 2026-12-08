package com.javaboard.repository.board;

import com.javaboard.domain.board.ArticleScrap;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ArticleScrapRepository extends JpaRepository<ArticleScrap, Long> {

    boolean existsByUserIdAndArticleId(Long userId, Long articleId);

    @Modifying
    @Query("delete from ArticleScrap s where s.userId = :userId and s.articleId = :articleId")
    int deleteMine(Long userId, Long articleId);

    @Modifying
    @Query("delete from ArticleScrap s where s.userId = :userId and s.id = :id")
    int deleteMineById(Long userId, Long id);

    @Modifying
    @Query("delete from ArticleScrap s where s.articleId = :articleId")
    void deleteByArticle(Long articleId);

    /** The member's scraps per board, among {@code boardIds}: board id and count. */
    @Query("select s.boardId, count(s) from ArticleScrap s where s.userId = :userId and s.boardId in :boardIds "
            + "group by s.boardId")
    List<Object[]> countByUser(Long userId, Collection<Long> boardIds);

    /** The member's scraps with their posts, newest scrap first: {@code [ArticleScrap, Article]}. */
    @Query("select s, a from ArticleScrap s join Article a on a.id = s.articleId "
            + "where s.userId = :userId and s.boardId in :boardIds order by s.createdAt desc, s.id desc")
    List<Object[]> findByUser(Long userId, Collection<Long> boardIds, Pageable pageable);
}
