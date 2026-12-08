package com.javaboard.dto.popular;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One popular post on the admin list.
 *
 * @param link      the post's address
 * @param reason    the criterion that made it popular (추천 or 조회)
 * @param blockedAt when an administrator removed it, {@code null} while it is on the popular posts
 */
@Schema(description = "인기글 관리 항목")
public record PopularArticleView(Long id, Long articleId, String board, String title, String link, String author,
                                 int recommends, int views, String reason, String selectedAt, String blockedAt) {

    public boolean blocked() {
        return blockedAt != null;
    }
}
