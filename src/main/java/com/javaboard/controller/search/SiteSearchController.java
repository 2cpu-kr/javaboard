package com.javaboard.controller.search;

import com.javaboard.controller.site.SitePage;
import com.javaboard.dto.search.SiteSearch;
import com.javaboard.service.search.BoardSearchLogs;
import com.javaboard.service.search.SiteSearchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Site search ({@code /search}, the header search box), open to everyone; results only from readable boards. */
@SitePage
public class SiteSearchController {

    private final SiteSearchService search;
    private final BoardSearchLogs searchLogs;

    public SiteSearchController(SiteSearchService search, BoardSearchLogs searchLogs) {
        this.search = search;
        this.searchLogs = searchLogs;
    }

    @GetMapping(value = "/search", produces = MediaType.TEXT_HTML_VALUE)
    public String search(@RequestParam(required = false) String q, @RequestParam(required = false) Long board,
                         @RequestParam(required = false) SiteSearch.Sort sort, @RequestParam(defaultValue = "1") int page,
                         Authentication authentication, HttpServletRequest request, Model model) {
        var query = new SiteSearch(q, board, sort);
        model.addAttribute("result", search.search(authentication, query, page));
        searchLogs.recordSite(query, page, request, authentication);
        return "search/results";
    }
}
