package com.javaboard.domain.security;

/**
 * Values of {@code acl_policies.action}: what a rule allows or denies on a resource. Member resources use READ,
 * WRITE, DELETE, DOWNLOAD (e.g. a board's posts and files); admin menus use READ (open the screen) and MANAGE
 * (change things on it). Add a constant for a new kind of action.
 */
public enum AclPermission {
    READ,
    WRITE,
    DELETE,
    DOWNLOAD,
    MANAGE
}
