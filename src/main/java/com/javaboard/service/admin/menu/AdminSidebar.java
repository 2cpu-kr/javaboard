package com.javaboard.service.admin.menu;

import com.javaboard.dto.admin.AdminMenuSection;
import com.javaboard.repository.menu.AdminMenuGroupRepository;
import com.javaboard.repository.menu.AdminMenuPositionRepository;
import com.javaboard.security.menu.AdminMenuAccess;
import com.javaboard.security.menu.AdminMenuRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * The admin sidebar as arranged: the menus above every group, then each group with its menus, in order. Kept in
 * memory (read again after a change commits, and at least every {@link #TTL} for other servers). A declared menu
 * with no place yet is shown last above the groups, so a menu is never lost; places of menus no longer declared are
 * skipped. Templates use {@link #visible()}.
 */
@Component
public class AdminSidebar {

    static final Duration TTL = Duration.ofSeconds(30);

    private record Snapshot(List<AdminMenuSection> sections, Instant until) {
    }

    private final AdminMenuGroupRepository groups;
    private final AdminMenuPositionRepository positions;
    private final AdminMenuRegistry registry;
    private final AdminMenuAccess access;
    private volatile Snapshot cached;

    public AdminSidebar(AdminMenuGroupRepository groups, AdminMenuPositionRepository positions,
                        AdminMenuRegistry registry, AdminMenuAccess access) {
        this.groups = groups;
        this.positions = positions;
        this.registry = registry;
        this.access = access;
    }

    /** Every section with every menu; the first is the one above the groups (it may be empty). */
    public List<AdminMenuSection> sections() {
        var now = Instant.now();
        var current = cached;
        if (current != null && now.isBefore(current.until())) {
            return current.sections();
        }
        var sections = load();
        cached = new Snapshot(sections, now.plus(TTL));
        return sections;
    }

    /** The sections with the menus the signed-in administrator may open; empty groups are left out. */
    public List<AdminMenuSection> visible() {
        return sections().stream().map(section -> section.only(menu -> access.canRead(menu.key())))
                .filter(section -> !section.menus().isEmpty()).toList();
    }

    /** The sections with the menus granted per administrator (for permission settings); empty groups are left out. */
    public List<AdminMenuSection> grantable() {
        return sections().stream().map(section -> section.only(menu -> registry.isGrantable(menu.key())))
                .filter(section -> !section.menus().isEmpty()).toList();
    }

    /** After the change commits (or at once when published outside a transaction). */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    void onChange(AdminMenuLayoutChangedEvent event) {
        cached = null;
    }

    private List<AdminMenuSection> load() {
        var placed = new HashSet<String>();
        var top = new ArrayList<>(menusIn(null, placed));
        var sections = new ArrayList<AdminMenuSection>();
        for (var group : groups.findAllByOrderBySortOrderAscIdAsc()) {
            sections.add(new AdminMenuSection(group.getId(), group.getName(), menusIn(group.getId(), placed)));
        }
        registry.all().stream().filter(menu -> !placed.contains(menu.key())).forEach(top::add);
        sections.addFirst(new AdminMenuSection(null, null, List.copyOf(top)));
        return List.copyOf(sections);
    }

    private List<AdminMenuRegistry.Menu> menusIn(Long groupId, HashSet<String> placed) {
        return positions.findInGroup(groupId).stream()
                .map(position -> registry.find(position.getMenuKey()))
                .flatMap(Optional::stream)
                .peek(menu -> placed.add(menu.key()))
                .toList();
    }
}
