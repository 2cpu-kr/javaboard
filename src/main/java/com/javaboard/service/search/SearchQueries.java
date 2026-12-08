package com.javaboard.service.search;

import com.javaboard.dto.board.ArticleSearch;
import com.javaboard.dto.search.SiteSearch;
import com.javaboard.service.wordfilter.WordFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * The searches people type on a board list and the site search: a query with a word of the search banned-word list
 * ({@link WordFilter#findInSearch}) is not searched (nor recorded in the statistics) and comes back with the refusal
 * to show; any other query is searched, then recorded with the number of results ({@link BoardSearchLogs}).
 */
@Service
public class SearchQueries {

    public static final String REFUSED = "검색할 수 없는 단어가 들어 있습니다: ";

    /** The search to run (no search when refused) and the refusal to show ({@code null}: none). */
    public record Checked<S>(S search, String refusal) {
    }

    private final WordFilter wordFilter;
    private final BoardSearchLogs logs;

    public SearchQueries(WordFilter wordFilter, BoardSearchLogs logs) {
        this.wordFilter = wordFilter;
        this.logs = logs;
    }

    public Checked<ArticleSearch> board(ArticleSearch.Field field, String query) {
        var refusal = refusal(query);
        return new Checked<>(new ArticleSearch(field, refusal == null ? query : null), refusal);
    }

    public Checked<SiteSearch> site(String query, Long board, SiteSearch.Sort sort) {
        var refusal = refusal(query);
        return new Checked<>(new SiteSearch(refusal == null ? query : null, board, sort), refusal);
    }

    /** Records a board list search that was run, with the number of posts it found. */
    public void recordBoard(Long boardId, ArticleSearch search, int page, long results, HttpServletRequest request,
                            Authentication authentication) {
        logs.record(boardId, search, page, results, request, authentication);
    }

    /** Records a site search that was run, with the number of posts it found. */
    public void recordSite(SiteSearch search, int page, long results, HttpServletRequest request,
                           Authentication authentication) {
        logs.recordSite(search, page, results, request, authentication);
    }

    private String refusal(String query) {
        return wordFilter.findInSearch(query).map(word -> REFUSED + word).orElse(null);
    }
}
