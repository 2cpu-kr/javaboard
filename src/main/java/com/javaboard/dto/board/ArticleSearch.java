package com.javaboard.dto.board;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * A board search: what to look in and the words (trimmed, at most 50 characters). An empty query means no search.
 */
public record ArticleSearch(Field field, String query) {

    public enum Field { TITLE, CONTENT, TITLE_CONTENT, AUTHOR }

    public static final ArticleSearch NONE = new ArticleSearch(Field.TITLE_CONTENT, "");

    public ArticleSearch {
        field = field == null ? Field.TITLE_CONTENT : field;
        query = query == null ? "" : query.strip();
        if (query.length() > 50) {
            query = query.substring(0, 50);
        }
    }

    public boolean active() {
        return !query.isEmpty();
    }

    /**
     * The query string that keeps this search on another page of the list, e.g. {@code ?page=2&field=TITLE&q=...};
     * empty for the first page without a search.
     */
    public String link(int page) {
        var parts = new ArrayList<String>();
        if (page > 1) {
            parts.add("page=" + page);
        }
        if (active()) {
            parts.add("field=" + field.name());
            parts.add("q=" + URLEncoder.encode(query, StandardCharsets.UTF_8));
        }
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }
}
