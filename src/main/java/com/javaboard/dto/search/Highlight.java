package com.javaboard.dto.search;

/** A piece of a title or snippet; {@code match} pieces are a searched word (shown marked, always escaped). */
public record Highlight(String text, boolean match) {
}
