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
 * to show; any other query is recorded ({@link BoardSearchLogs}) and searched.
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

    public Checked<ArticleSearch> board(Long boardId, ArticleSearch.Field field, String query, int page,
                                        HttpServletRequest request, Authentication authentication) {
        var refusal = refusal(query);
        var search = new ArticleSearch(field, refusal == null ? query : null);
        logs.record(boardId, search, page, request, authentication);
        return new Checked<>(search, refusal);
    }

    public Checked<SiteSearch> site(String query, Long board, SiteSearch.Sort sort, int page,
                                    HttpServletRequest request, Authentication authentication) {
        var refusal = refusal(query);
        var search = new SiteSearch(refusal == null ? query : null, board, sort);
        logs.recordSite(search, page, request, authentication);
        return new Checked<>(search, refusal);
    }

    private String refusal(String query) {
        return wordFilter.findInSearch(query).map(word -> REFUSED + word).orElse(null);
    }
}
