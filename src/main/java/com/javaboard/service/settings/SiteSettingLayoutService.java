package com.javaboard.service.settings;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.domain.settings.SiteSettingGroup;
import com.javaboard.dto.settings.SiteSettingGroupRequest;
import com.javaboard.dto.settings.SiteSettingPlaceRequest;
import com.javaboard.dto.settings.SiteSettingsPageView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.settings.SiteSettingGroupRepository;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.audit.AuditRecorder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * How the settings screen is arranged: groups administrators make, name, order and delete, and where each setting
 * sits (its group and place). System and added settings alike may be moved. Deleting a group puts its settings last
 * in 미분류. Every change is audited; moving one place that is not possible (first up, last down) changes nothing.
 */
@Service
public class SiteSettingLayoutService {

    private final SiteSettingRepository settings;
    private final SiteSettingGroupRepository groups;
    private final SiteSettingPlacement placement;
    private final SiteSettingService settingService;
    private final AuditRecorder auditRecorder;

    public SiteSettingLayoutService(SiteSettingRepository settings, SiteSettingGroupRepository groups,
                                    SiteSettingPlacement placement, SiteSettingService settingService,
                                    AuditRecorder auditRecorder) {
        this.settings = settings;
        this.groups = groups;
        this.placement = placement;
        this.settingService = settingService;
        this.auditRecorder = auditRecorder;
    }

    @Transactional(readOnly = true)
    public SiteSettingsPageView page() {
        var ordered = groups.findAllByOrderBySortOrderAscIdAsc().stream()
                .map(group -> new SiteSettingsPageView.Group(group.getId(), group.getName(),
                        settings.findInGroup(group.getId()).stream().map(settingService::toResponse).toList()))
                .toList();
        return new SiteSettingsPageView(ordered,
                settings.findInGroup(null).stream().map(settingService::toResponse).toList());
    }

    @Transactional
    public void place(String key, SiteSettingPlaceRequest request) {
        var setting = settings.findById(key)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "설정을 찾을 수 없습니다."));
        if (request.direction() != null) {
            if (!request.direction().move(settings.findInGroup(setting.getGroupId()), setting, SiteSetting::moveTo)) {
                return;
            }
        } else {
            Long groupId = request.groupId() == null ? null : group(request.groupId()).getId();
            if (Objects.equals(groupId, setting.getGroupId())) {
                return;
            }
            placement.placeAtEnd(setting, groupId);
        }
        auditRecorder.recordAdminAction(AuditAction.SITE_SETTING_PLACE, key);
    }

    @Transactional
    public Long createGroup(SiteSettingGroupRequest request) {
        var name = requireName(request, null);
        var group = placement.group(name);
        auditRecorder.recordAdminAction(AuditAction.SITE_SETTING_GROUP_CREATE, String.valueOf(group.getId()));
        return group.getId();
    }

    /** Renames the group ({@code name}) or moves it one place ({@code direction}). */
    @Transactional
    public void updateGroup(Long id, SiteSettingGroupRequest request) {
        var group = group(id);
        if (request.direction() != null) {
            if (!request.direction().move(groups.findAllByOrderBySortOrderAscIdAsc(), group, SiteSettingGroup::moveTo)) {
                return;
            }
        } else {
            var name = requireName(request, group);
            if (name.equals(group.getName())) {
                return;
            }
            group.rename(name);
        }
        auditRecorder.recordAdminAction(AuditAction.SITE_SETTING_GROUP_UPDATE, String.valueOf(id));
    }

    /** Deletes the group; its settings go last in 미분류, in their order. */
    @Transactional
    public void deleteGroup(Long id) {
        var group = group(id);
        for (var setting : settings.findInGroup(id)) {
            placement.placeAtEnd(setting, null);
        }
        groups.delete(group);
        auditRecorder.recordAdminAction(AuditAction.SITE_SETTING_GROUP_DELETE, String.valueOf(id));
    }

    private SiteSettingGroup group(Long id) {
        return groups.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "설정 그룹을 찾을 수 없습니다."));
    }

    /** The new name: required, and not another group's (409). */
    private String requireName(SiteSettingGroupRequest request, SiteSettingGroup current) {
        if (request.name() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "name", "그룹 이름을 입력하세요.");
        }
        var taken = groups.findByName(request.name()).filter(other -> other != current);
        if (taken.isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "name", "이미 사용 중인 그룹 이름입니다.");
        }
        return request.name();
    }
}
