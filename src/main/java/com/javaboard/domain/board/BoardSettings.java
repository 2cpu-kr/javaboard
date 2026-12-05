package com.javaboard.domain.board;

/** The changeable settings of a {@link Board} (all but its code and group). */
public record BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                            int sortOrder, boolean active) {
}
