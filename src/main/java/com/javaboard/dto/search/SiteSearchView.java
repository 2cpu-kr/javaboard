package com.javaboard.dto.search;

import com.javaboard.dto.common.PageNavigation;

import java.util.List;

/**
 * A page of site search results: the readable boards that have results with their counts (tabs), the posts in the
 * chosen order and page links.
 *
 * @param total results on every readable board (the 전체 tab)
 */
public record SiteSearchView(SiteSearch search, long total, List<Tab> tabs, List<Result> results,
                             PageNavigation navigation) {

    public record Tab(Long boardId, String name, long count) {
    }

    /**
     * @param inComments the words were found only in the post's comments
     */
    public record Result(Long id, String boardCode, String boardName, List<Highlight> title, List<Highlight> snippet,
                         String author, Integer authorLevel, String date, int comments, boolean inComments) {
    }

    public static SiteSearchView empty(SiteSearch search) {
        return new SiteSearchView(search, 0, List.of(), List.of(), PageNavigation.of(1, 0));
    }
}
