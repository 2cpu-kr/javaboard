package com.javaboard.dto.settings;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "사이트 설정 수정 또는 등록 요청")
public record SiteSettingUpdateRequest(
        @NotBlank @Size(max = 100)
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "설정 키에는 영문, 숫자, 점, 밑줄, 하이픈만 사용할 수 있습니다.")
        @Schema(description = "수정하거나 등록할 설정 키. 앞뒤 공백은 제거합니다.", example = "point.enabled")
        String settingKey,
        @NotNull
        @Schema(description = "문자열로 저장할 설정 값. 빈 문자열을 허용합니다.", example = "false")
        String settingValue,
        @NotBlank @Size(max = 20)
        @Pattern(regexp = "STRING|BOOLEAN|NUMBER|JSON", message = "지원하지 않는 설정 값 유형입니다.")
        @Schema(description = "설정 값의 유형", example = "BOOLEAN")
        String valueType,
        @Size(max = 255)
        @Schema(description = "설정 설명. 수정 시 생략하거나 null이면 기존 설명을 유지합니다.", example = "포인트 시스템 사용 여부")
        String description
) {
    public SiteSettingUpdateRequest {
        if (settingKey != null) {
            settingKey = settingKey.strip();
        }
    }
}
