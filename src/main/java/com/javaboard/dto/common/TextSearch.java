package com.javaboard.dto.common;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A list search from a {@code fragments/search :: form} ({@code field}, {@code q}): where to look and the words. An
 * empty query means no search. Implementations are records that normalize the query with {@link #normalize}.
 */
public interface TextSearch {

    /** Longest query kept; the rest is cut off. */
    int MAX_LENGTH = 50;

    SearchField field();

    String query();

    /** The choices the form offers, the default first. */
    List<? extends SearchField> fields();

    default boolean active() {
        return !query().isEmpty();
    }

    /** The {@code LIKE} pattern (lower case, wildcards escaped with {@code \}) that finds the query anywhere. */
    default String likePattern() {
        return "%" + query().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    /**
     * The query string that keeps this search on another page of the list, e.g. {@code ?page=2&field=TITLE&q=...};
     * empty for the first page without a search.
     */
    default String link(int page) {
        var parts = new ArrayList<String>();
        if (page > 1) {
            parts.add("page=" + page);
        }
        if (active()) {
            parts.add("field=" + field().name());
            parts.add("q=" + URLEncoder.encode(query(), StandardCharsets.UTF_8));
        }
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }

    /** The typed words trimmed and cut to {@value #MAX_LENGTH} characters; never {@code null}. */
    static String normalize(String query) {
        var trimmed = query == null ? "" : query.strip();
        return trimmed.length() > MAX_LENGTH ? trimmed.substring(0, MAX_LENGTH) : trimmed;
    }
}
