package com.javaboard.domain.board;

/**
 * The changeable settings of a {@link Board} (all but its code and group).
 *
 * @param reports members may report its posts and comments (신고)
 */
public record BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                            int sortOrder, boolean active, BoardVoting voting, boolean reports) {

    /** Without reports. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, false);
    }

    /** Without votes or reports. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, BoardVoting.OFF);
    }

    public BoardSettings {
        voting = voting == null ? BoardVoting.OFF : voting;
    }
}
