package com.javaboard.repository.attachment;

import com.javaboard.domain.attachment.ArticleAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public interface ArticleAttachmentRepository extends JpaRepository<ArticleAttachment, Long> {

    List<ArticleAttachment> findByArticleIdOrderByPositionAscIdAsc(Long articleId);

    /** The image attachments of these posts of one board, in file order (for picture lists). */
    @Query("select a from ArticleAttachment a where a.boardId = :boardId and a.articleId in :articleIds "
            + "and a.imageType is not null order by a.articleId, a.position, a.id")
    List<ArticleAttachment> findImagesOf(@Param("boardId") Long boardId, @Param("articleIds") Collection<Long> articleIds);

    Optional<ArticleAttachment> findByIdAndArticleId(Long id, Long articleId);

    /** Counts a download without loading or touching the row otherwise. */
    @Modifying
    @Query("update ArticleAttachment a set a.downloadCount = a.downloadCount + 1 where a.id = :id")
    int countDownload(@Param("id") Long id);

    @Query("select a.articleId, count(a) from ArticleAttachment a where a.articleId in :articleIds group by a.articleId")
    List<Object[]> countRows(@Param("articleIds") Collection<Long> articleIds);

    /** How many files each of the posts has (posts without files are left out). */
    default Map<Long, Long> countsByArticle(Collection<Long> articleIds) {
        if (articleIds.isEmpty()) {
            return Map.of();
        }
        return countRows(articleIds).stream().collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
    }
}
