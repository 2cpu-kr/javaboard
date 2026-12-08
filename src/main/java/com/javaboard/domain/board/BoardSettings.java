package com.javaboard.domain.board;

/**
 * The changeable settings of a {@link Board} (all but its code and group).
 *
 * @param reports members may report its posts and comments (신고)
 * @param polls       authors may add a poll (투표) to their posts
 * @param attachments whether and which files posts may carry (첨부 파일)
 * @param editor      plain text or the web editor (웹편집기) for post text
 * @param newMark     how long posts and comments are marked new ("N")
 * @param skin        the built-in look of its list (스킨), {@value #DEFAULT_SKIN} when not given
 * @param latestSkin  the built-in look of its home page widget (최신글 스킨), {@value #DEFAULT_SKIN} when not given
 * @param secretMode  whether posts and comments may be secret (비밀글)
 * @param listScope   whose posts the list shows (1:1 문의: only the viewer's own)
 * @param popular     whether and when its posts become popular posts (인기글)
 */
public record BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                            int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                            BoardAttachments attachments, BoardEditor editor, NewMark newMark,
                            String skin, String latestSkin, boolean scraps, SecretMode secretMode,
                            ListScope listScope, BoardPopular popular) {

    /** The skin a board has unless one is chosen. */
    public static final String DEFAULT_SKIN = "basic";

    /** Without popular posts. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments, BoardEditor editor, NewMark newMark, String skin,
                         String latestSkin, boolean scraps, SecretMode secretMode, ListScope listScope) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                editor, newMark, skin, latestSkin, scraps, secretMode, listScope, BoardPopular.OFF);
    }

    /** Without secret posts. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments, BoardEditor editor, NewMark newMark, String skin,
                         String latestSkin, boolean scraps) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                editor, newMark, skin, latestSkin, scraps, SecretMode.OFF, ListScope.ALL);
    }

    /** Without scraps. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments, BoardEditor editor, NewMark newMark, String skin,
                         String latestSkin) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                editor, newMark, skin, latestSkin, false);
    }

    /** With the basic latest-post skin. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments, BoardEditor editor, NewMark newMark, String skin) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                editor, newMark, skin, DEFAULT_SKIN);
    }

    /** With the basic skin. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments, BoardEditor editor, NewMark newMark) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                editor, newMark, DEFAULT_SKIN);
    }

    /** With the default new mark (24 hours). */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments, BoardEditor editor) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                editor, NewMark.DEFAULT);
    }

    /** With the plain text editor. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls,
                         BoardAttachments attachments) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls, attachments,
                BoardEditor.TEXT);
    }

    /** Without attachments. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports, boolean polls) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, polls,
                BoardAttachments.OFF);
    }

    /** Without polls. */
    public BoardSettings(String name, String description, int pageRows, DeletedCommentDisplay deletedCommentDisplay,
                         int sortOrder, boolean active, BoardVoting voting, boolean reports) {
        this(name, description, pageRows, deletedCommentDisplay, sortOrder, active, voting, reports, false);
    }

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
        attachments = attachments == null ? BoardAttachments.OFF : attachments;
        editor = editor == null ? BoardEditor.TEXT : editor;
        newMark = newMark == null ? NewMark.DEFAULT : newMark;
        skin = skin == null || skin.isBlank() ? DEFAULT_SKIN : skin;
        latestSkin = latestSkin == null || latestSkin.isBlank() ? DEFAULT_SKIN : latestSkin;
        secretMode = secretMode == null ? SecretMode.OFF : secretMode;
        listScope = listScope == null ? ListScope.ALL : listScope;
        popular = popular == null ? BoardPopular.OFF : popular;
    }
}
