package com.javaboard.domain.security;

/**
 * Values of {@code acl_policies.action}: what a rule allows or denies on a resource. Boards use READ (list and read),
 * WRITE (new posts), REPLY (answer a post), COMMENT and MANAGE (delete others' posts and comments, notices); admin
 * menus use READ (open the screen) and MANAGE (change things on it). A new constant needs a migration widening the
 * {@code ck_acl_action} constraint (V8).
 */
public enum AclPermission {
    /** Seeing a board's list (and searching it), apart from reading its posts. */
    LIST,
    READ,
    WRITE,
    REPLY,
    COMMENT,
    DELETE,
    DOWNLOAD,
    MANAGE
}
