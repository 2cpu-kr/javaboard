package com.javaboard.dto.point;

/**
 * What the admin point history is narrowed to.
 *
 * @param username the member asked for ({@code ""} = everyone)
 * @param userId   that member, or {@code null} (everyone, or nobody has that username)
 * @param balance  that member's points, or {@code null}
 * @param boardId  one board, or {@code null}
 */
public record PointFilter(String username, Long userId, Long balance, Long boardId) {

    /** A username was asked for and nobody has it: the list is empty. */
    public boolean unknown() {
        return !username.isEmpty() && userId == null;
    }
}
