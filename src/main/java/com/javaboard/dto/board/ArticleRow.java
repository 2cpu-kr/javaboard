package com.javaboard.dto.board;

/**
 * One line of a board's list.
 *
 * @param number the number shown in the list (newest highest), or {@code null} for a notice
 * @param depth  0 for a first post, then one per reply level (indented)
 * @param fresh  written in the last 24 hours
 * @param comments comments on it that are not deleted
 */
public record ArticleRow(Long id, Long number, String title, String author, String date, int views, int depth,
                         boolean notice, boolean fresh, int comments) {
}
