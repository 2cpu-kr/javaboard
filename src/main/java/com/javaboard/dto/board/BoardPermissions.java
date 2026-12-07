package com.javaboard.dto.board;

import com.javaboard.domain.security.AclPermission;

import java.util.Set;

/**
 * What the viewer may do on one board, for its pages' buttons and checks: {@code list} opens the post list,
 * {@code read} the posts themselves; downloading also needs reading.
 */
public record BoardPermissions(boolean read, boolean write, boolean reply, boolean comment, boolean manage,
                               boolean download, boolean list) {

    public static BoardPermissions of(Set<AclPermission> granted) {
        return new BoardPermissions(granted.contains(AclPermission.READ), granted.contains(AclPermission.WRITE),
                granted.contains(AclPermission.REPLY), granted.contains(AclPermission.COMMENT),
                granted.contains(AclPermission.MANAGE), granted.contains(AclPermission.READ)
                        && granted.contains(AclPermission.DOWNLOAD), granted.contains(AclPermission.LIST));
    }
}
