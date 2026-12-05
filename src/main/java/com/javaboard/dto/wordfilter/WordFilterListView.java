package com.javaboard.dto.wordfilter;

/** One word list as the admin screen shows it: its words one per line, and how many. */
public record WordFilterListView(String id, String title, String description, String words, int count) {
}
