package com.javaboard.controller.admin.settings;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.settings.SiteSettingGroupRequest;
import com.javaboard.dto.settings.SiteSettingPlaceRequest;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.settings.SiteSettingLayoutService;
import com.javaboard.service.settings.SiteSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Deleting added settings and arranging the settings screen (groups, order). CSRF tokens are required. */
@AdminMenu("settings")
@RestController
@RequestMapping("/api/admin/settings")
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
@Tag(name = "Admin - Site Settings", description = "사이트 설정 관리 API")
public class SiteSettingLayoutAdminController {

    private final SiteSettingService settings;
    private final SiteSettingLayoutService layout;

    public SiteSettingLayoutAdminController(SiteSettingService settings, SiteSettingLayoutService layout) {
        this.settings = settings;
        this.layout = layout;
    }

    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "관리자가 추가한 설정 삭제", description = "시스템 설정은 삭제할 수 없습니다(400).",
            security = @SecurityRequirement(name = "basicAuth"))
    public void delete(@PathVariable String key) {
        settings.delete(key);
    }

    @PatchMapping(value = "/{key}/place", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "설정 위치 변경", description = "direction이 있으면 그룹 안에서 한 칸 이동, 없으면 groupId 그룹의 끝으로(null이면 미분류).",
            security = @SecurityRequirement(name = "basicAuth"))
    public void place(@PathVariable String key, @RequestBody SiteSettingPlaceRequest request) {
        layout.place(key, request);
    }

    @PostMapping(value = "/groups", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "설정 그룹 만들기", description = "맨 뒤에 추가합니다. 이름이 겹치면 409.",
            security = @SecurityRequirement(name = "basicAuth"))
    public Map<String, Long> createGroup(@Valid @RequestBody SiteSettingGroupRequest request) {
        return Map.of("id", layout.createGroup(request));
    }

    @PatchMapping(value = "/groups/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "설정 그룹 이름 변경 또는 이동", description = "direction이 있으면 한 칸 이동, 없으면 name으로 이름을 바꿉니다.",
            security = @SecurityRequirement(name = "basicAuth"))
    public void updateGroup(@PathVariable Long id, @Valid @RequestBody SiteSettingGroupRequest request) {
        layout.updateGroup(id, request);
    }

    @DeleteMapping("/groups/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "설정 그룹 삭제", description = "그룹의 설정은 미분류 끝으로 옮겨집니다.",
            security = @SecurityRequirement(name = "basicAuth"))
    public void deleteGroup(@PathVariable Long id) {
        layout.deleteGroup(id);
    }
}
