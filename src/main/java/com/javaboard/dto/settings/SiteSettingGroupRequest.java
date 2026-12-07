package com.javaboard.dto.settings;

import com.javaboard.domain.settings.SiteSettingGroup;
import com.javaboard.dto.common.MoveDirection;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** Makes or renames a group ({@code name}), or moves it one place ({@code direction}). */
@Schema(description = "설정 그룹 만들기·이름 바꾸기(name) 또는 한 칸 이동(direction)")
public record SiteSettingGroupRequest(
        @Size(max = SiteSettingGroup.NAME_MAX, message = "그룹 이름은 50자 이하로 입력하세요.")
        @Schema(description = "그룹 이름. 앞뒤 공백을 제거합니다.", example = "사이트")
        String name,
        @Schema(description = "한 칸 위(UP) 또는 아래(DOWN)", example = "DOWN")
        MoveDirection direction
) {
    public SiteSettingGroupRequest {
        name = name == null || name.isBlank() ? null : name.strip();
    }
}
