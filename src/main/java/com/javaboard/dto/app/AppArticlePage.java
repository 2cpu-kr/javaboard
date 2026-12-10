package com.javaboard.dto.app;

import com.javaboard.dto.board.ArticleListView;
import com.javaboard.dto.board.ArticleRow;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/** One page of a board's list for the app: notices (first page, not searching) and posts. */
@Schema(description = "글 목록 한 페이지")
public record AppArticlePage(List<ArticleRow> notices, List<ArticleRow> rows, long total, int page, int totalPages) {

    public static AppArticlePage of(ArticleListView list) {
        return new AppArticlePage(list.notices(), list.rows(), list.total(), list.navigation().current(),
                list.navigation().total());
    }
}
