package com.javaboard.dto.common;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The words of a search, each looked for on its own (a result has every word somewhere): split on spaces, lower case,
 * repeats dropped, at most {@value #MAX_WORDS}.
 */
public record SearchWords(List<String> words) {

    public static final int MAX_WORDS = 5;

    public SearchWords {
        words = List.copyOf(words);
    }

    public static SearchWords of(String query) {
        if (query == null || query.isBlank()) {
            return new SearchWords(List.of());
        }
        return new SearchWords(Arrays.stream(query.strip().split("\\s+")).map(word -> word.toLowerCase(Locale.ROOT))
                .distinct().limit(MAX_WORDS).toList());
    }

    public boolean isEmpty() {
        return words.isEmpty();
    }

    /** The {@code LIKE} pattern (wildcards escaped with {@code \}) that finds the word anywhere. */
    public static String likePattern(String word) {
        return "%" + word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
