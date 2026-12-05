package com.javaboard.dto.board;

import com.javaboard.dto.common.PageNavigation;

import java.util.List;

/** A page of a board's list: the notices (first page, not searching), the posts, and page links. */
public record ArticleListView(List<ArticleRow> notices, List<ArticleRow> rows, long total, PageNavigation navigation,
                              ArticleSearch search) {
}
