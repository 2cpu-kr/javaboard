package com.javaboard.domain.security;

/**
 * Values of {@code acl_policies.action}: what a rule allows or denies on a resource. Boards use READ (list and read),
 * WRITE (new posts), REPLY (answer a post), COMMENT and MANAGE (delete others' posts and comments, notices); admin
 * menus use READ (open the screen) and MANAGE (change things on it). A new constant needs a migration widening the
 * {@code ck_acl_action} constraint (V8).
 */
public enum AclPermission {
    /** Seeing a board's list (and searching it), apart from reading its posts. */
    LIST("목록"),
    READ("읽기"),
    WRITE("글쓰기"),
    REPLY("답글"),
    COMMENT("댓글"),
    DELETE("삭제"),
    DOWNLOAD("다운로드"),
    MANAGE("관리");

    private final String label;

    AclPermission(String label) {
        this.label = label;
    }

    /** The name admin screens show (the same as the permission table's column). */
    public String label() {
        return label;
    }
}
