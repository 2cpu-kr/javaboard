package com.javaboard.service.search;

import java.util.Locale;
import java.util.regex.Pattern;

/** How searches are grouped in the statistics: lower case, runs of spaces made one ("Cat  Food" and "cat food"). */
public final class SearchKeywords {

    private static final Pattern SPACES = Pattern.compile("\\s+");

    private SearchKeywords() {
    }

    public static String statKey(String query) {
        return SPACES.matcher(query.strip()).replaceAll(" ").toLowerCase(Locale.ROOT);
    }
}
