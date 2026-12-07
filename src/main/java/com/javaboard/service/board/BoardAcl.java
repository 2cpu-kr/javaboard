package com.javaboard.service.board;

import com.javaboard.domain.security.AclPermission;
import com.javaboard.domain.security.AclSubjectType;
import com.javaboard.dto.acl.AclGrantRequest;
import com.javaboard.service.acl.AclResourceRef;

import java.util.List;
import java.util.Optional;

/** The ACL resources of the board module: {@code BOARD_GROUP} and {@code BOARD}, keyed by id. */
public final class BoardAcl {

    public static final String GROUP = "BOARD_GROUP";
    public static final String BOARD = "BOARD";

    /** What can be allowed on a board or a group of boards, in permission table order. */
    public static final List<AclPermission> PERMISSIONS = List.of(AclPermission.LIST, AclPermission.READ, AclPermission.WRITE,
            AclPermission.REPLY, AclPermission.COMMENT, AclPermission.DOWNLOAD, AclPermission.MANAGE);

    /**
     * The rules a new group starts with, so its boards are usable at once: everyone (level 1 and above) sees the
     * lists, reads and downloads attachments, members (level 2 and above) write, reply and comment. Administrators
     * change them on the group's permission table.
     */
    static final List<AclGrantRequest> NEW_GROUP_GRANTS = List.of(
            new AclGrantRequest(AclSubjectType.LEVEL, "1", AclPermission.LIST),
            new AclGrantRequest(AclSubjectType.LEVEL, "1", AclPermission.READ),
            new AclGrantRequest(AclSubjectType.LEVEL, "1", AclPermission.DOWNLOAD),
            new AclGrantRequest(AclSubjectType.LEVEL, "2", AclPermission.WRITE),
            new AclGrantRequest(AclSubjectType.LEVEL, "2", AclPermission.REPLY),
            new AclGrantRequest(AclSubjectType.LEVEL, "2", AclPermission.COMMENT));

    private BoardAcl() {
    }

    public static AclResourceRef group(Long id) {
        return new AclResourceRef(GROUP, String.valueOf(id));
    }

    public static AclResourceRef board(Long id) {
        return new AclResourceRef(BOARD, String.valueOf(id));
    }

    /** The id in a resource key, or empty when the key is not one. */
    static Optional<Long> id(String key) {
        if (key == null || key.isEmpty() || key.length() > 18 || !key.chars().allMatch(Character::isDigit)) {
            return Optional.empty();
        }
        return Optional.of(Long.parseLong(key));
    }
}
