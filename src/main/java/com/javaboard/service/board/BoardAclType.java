package com.javaboard.service.board;

import com.javaboard.domain.security.AclPermission;
import com.javaboard.repository.board.BoardRepository;
import com.javaboard.service.acl.AclResourceEntry;
import com.javaboard.service.acl.AclResourceRef;
import com.javaboard.service.acl.AclResourceType;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Permissions on a board ({@code BOARD} + id); while it has none of its own, its group's apply. */
@Component
class BoardAclType implements AclResourceType {

    private final BoardRepository boards;

    BoardAclType(BoardRepository boards) {
        this.boards = boards;
    }

    @Override
    public String type() {
        return BoardAcl.BOARD;
    }

    @Override
    public String label() {
        return "게시판";
    }

    /** Boards in display order (by group, then their own order), each under its group. */
    @Override
    public List<AclResourceEntry> entries() {
        return boards.findAllInOrder().stream().map(board -> new AclResourceEntry(String.valueOf(board.getId()),
                board.getName(), BoardAcl.group(board.getGroup().getId()))).toList();
    }

    @Override
    public String adminMenu() {
        return BoardAdminService.MENU;
    }

    @Override
    public List<AclPermission> permissions() {
        return BoardAcl.PERMISSIONS;
    }

    @Override
    public boolean exists(String key) {
        return BoardAcl.id(key).map(boards::existsById).orElse(false);
    }

    @Override
    public Optional<AclResourceRef> parentOf(String key) {
        return Optional.ofNullable(parentsOf(List.of(key)).get(key));
    }

    /** One query for any number of boards. */
    @Override
    public Map<String, AclResourceRef> parentsOf(Collection<String> keys) {
        var ids = keys.stream().map(BoardAcl::id).flatMap(Optional::stream).toList();
        var parents = new HashMap<String, AclResourceRef>();
        if (!ids.isEmpty()) {
            for (var row : boards.findGroupIds(ids)) {
                parents.put(String.valueOf(row[0]), BoardAcl.group((Long) row[1]));
            }
        }
        return parents;
    }
}
