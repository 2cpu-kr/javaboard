package com.javaboard.domain.board;

/** The changeable settings of a {@link Board} (all but its code and group). */
public record BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                            int sortOrder, boolean active, BoardVoting voting) {

    /** Without votes. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, BoardVoting.OFF);
    }

    public BoardSettings {
        voting = voting == null ? BoardVoting.OFF : voting;
    }
}
