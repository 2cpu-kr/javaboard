package com.javaboard.dto.wordfilter;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Map;

@Schema(description = "금지어 목록 수정 요청")
public record WordFilterUpdateRequest(
        @NotEmpty(message = "바꿀 목록을 보내세요.")
        @Schema(description = "목록 id(content, nickname, allowed)별 단어. 한 줄에 하나(쉼표로 나눠도 됨), 빠진 목록은 그대로 둡니다.",
                example = "{\"content\":\"병신\\n지랄\",\"allowed\":\"시발점\"}")
        Map<String, @Size(max = 10000, message = "목록은 10,000자까지 입력할 수 있습니다.") String> lists
) {
}
