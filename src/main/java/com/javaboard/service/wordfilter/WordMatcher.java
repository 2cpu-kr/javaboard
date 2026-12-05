package com.javaboard.service.wordfilter;

import java.util.List;
import java.util.Optional;

/**
 * Finds the first banned word in a text, comparing as {@link WordFilterText#normalize} does. Allowed words are taken
 * out of the text first, so a banned word inside one of them does not count.
 */
record WordMatcher(List<Entry> banned, List<String> allowed) {

    static final WordMatcher EMPTY = new WordMatcher(List.of(), List.of());

    /** A banned word as the administrator wrote it, and its compared form. */
    record Entry(String word, String normalized) {
    }

    static WordMatcher of(List<String> bannedWords, List<String> allowedWords) {
        return new WordMatcher(bannedWords.stream().map(word -> new Entry(word, WordFilterText.normalize(word))).toList(),
                allowedWords.stream().map(WordFilterText::normalize).toList());
    }

    /** The banned word the text contains, as the administrator wrote it. */
    Optional<String> find(String text) {
        if (banned.isEmpty() || text == null || text.isBlank()) {
            return Optional.empty();
        }
        var compared = WordFilterText.normalize(text);
        for (var exception : allowed) {
            // Blanked out with a character normalize() never keeps, so nothing can match across it.
            compared = compared.replace(exception, " ".repeat(exception.length()));
        }
        for (var entry : banned) {
            if (compared.contains(entry.normalized())) {
                return Optional.of(entry.word());
            }
        }
        return Optional.empty();
    }
}
