package com.javaboard.service.search;

import com.javaboard.dto.common.SearchWords;
import com.javaboard.dto.search.Highlight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Marks the searched words in a title and cuts a snippet of the text around the first one (ignoring case). */
final class SearchHighlighter {

    static final int SNIPPET_LENGTH = 160;
    private static final int BEFORE = 40;

    private SearchHighlighter() {
    }

    /** The text in pieces, the searched words marked (longer words first where they overlap). */
    static List<Highlight> parts(String text, SearchWords words) {
        var sorted = words.words().stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();
        var parts = new ArrayList<Highlight>();
        var plain = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            var word = wordAt(text, i, sorted);
            if (word == null) {
                plain.append(text.charAt(i++));
                continue;
            }
            if (!plain.isEmpty()) {
                parts.add(new Highlight(plain.toString(), false));
                plain.setLength(0);
            }
            parts.add(new Highlight(text.substring(i, i + word.length()), true));
            i += word.length();
        }
        if (!plain.isEmpty()) {
            parts.add(new Highlight(plain.toString(), false));
        }
        return List.copyOf(parts);
    }

    /** Whether any word is in the text. */
    static boolean contains(String text, SearchWords words) {
        return firstMatch(text, words) >= 0;
    }

    /**
     * About {@value #SNIPPET_LENGTH} characters of the text on one line, starting a little before the first searched
     * word (from the start when none is in it), with "…" where it was cut; words marked.
     */
    static List<Highlight> snippet(String text, SearchWords words) {
        var line = text.replaceAll("\\s+", " ").strip();
        int first = firstMatch(line, words);
        int start = first <= BEFORE ? 0 : first - BEFORE;
        int end = Math.min(line.length(), start + SNIPPET_LENGTH);
        var cut = (start > 0 ? "…" : "") + line.substring(start, end) + (end < line.length() ? "…" : "");
        return parts(cut, words);
    }

    private static int firstMatch(String text, SearchWords words) {
        for (int i = 0; i < text.length(); i++) {
            if (wordAt(text, i, words.words()) != null) {
                return i;
            }
        }
        return -1;
    }

    private static String wordAt(String text, int index, List<String> words) {
        for (var word : words) {
            if (text.regionMatches(true, index, word, 0, word.length())) {
                return word;
            }
        }
        return null;
    }
}
