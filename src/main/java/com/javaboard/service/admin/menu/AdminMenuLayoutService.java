package com.javaboard.service.admin.menu;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.dto.common.GroupRequest;
import com.javaboard.dto.common.PlaceRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.menu.AdminMenuPositionRepository;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.common.GroupedLayoutOperations;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * How super administrators arrange the admin sidebar: groups they make, name, order and delete, and where each menu
 * sits, by the rules of {@link com.javaboard.service.common.GroupedLayout}. Deleting a group puts its menus last above
 * the groups. Every change is audited and announced ({@link AdminMenuLayoutChangedEvent}); a move that is not possible
 * changes and records nothing.
 */
@Service
public class AdminMenuLayoutService implements GroupedLayoutOperations {

    private final AdminMenuPositionRepository positions;
    private final AdminMenuPlacement placement;
    private final AuditRecorder auditRecorder;
    private final ApplicationEventPublisher events;

    public AdminMenuLayoutService(AdminMenuPositionRepository positions, AdminMenuPlacement placement,
                                  AuditRecorder auditRecorder, ApplicationEventPublisher events) {
        this.positions = positions;
        this.placement = placement;
        this.auditRecorder = auditRecorder;
        this.events = events;
    }

    @Override
    @Transactional
    public void place(String key, PlaceRequest request) {
        var position = positions.findById(key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "메뉴를 찾을 수 없습니다."));
        if (placement.layout().place(position, request)) {
            changed(AuditAction.ADMIN_MENU_PLACE, key);
        }
    }

    @Override
    @Transactional
    public Long createGroup(GroupRequest request) {
        var group = placement.layout().createGroup(request);
        changed(AuditAction.ADMIN_MENU_GROUP_CREATE, String.valueOf(group.getId()));
        return group.getId();
    }

    @Override
    @Transactional
    public void updateGroup(Long id, GroupRequest request) {
        var layout = placement.layout();
        if (layout.updateGroup(layout.group(id), request)) {
            changed(AuditAction.ADMIN_MENU_GROUP_UPDATE, String.valueOf(id));
        }
    }

    /** Deletes the group; its menus go last above the groups, in their order. */
    @Override
    @Transactional
    public void deleteGroup(Long id) {
        var layout = placement.layout();
        layout.deleteGroup(layout.group(id));
        changed(AuditAction.ADMIN_MENU_GROUP_DELETE, String.valueOf(id));
    }

    private void changed(AuditAction action, String targetId) {
        auditRecorder.recordAdminAction(action, targetId);
        events.publishEvent(new AdminMenuLayoutChangedEvent());
    }
}
