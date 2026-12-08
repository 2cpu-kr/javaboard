package com.javaboard.dto.block;

import com.javaboard.dto.common.Codes;
import com.javaboard.dto.common.PlainText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "이메일 도메인 차단 등록·수정 요청")
public record EmailDomainBlockRequest(
        @NotBlank(message = "차단할 도메인을 입력하세요.") @Size(max = 20000, message = "한 번에 입력한 도메인이 너무 많습니다.")
        @Schema(description = "도메인. 등록은 줄바꿈·공백·쉼표로 나눠 여러 개(최대 500개), 수정은 하나. 앞의 @·*.은 빼고 저장하며 "
                + "하위 도메인까지 막습니다(test.com은 mail.test.com도, 점 없는 xyz는 모든 .xyz).", example = "test.com\nmailinator.com")
        String domains,
        @Size(max = 255, message = "사유는 255자 이하여야 합니다.")
        @PlainText(message = "사유에 줄바꿈이나 제어 문자는 넣을 수 없습니다.")
        @Schema(description = "관리용 메모", example = "일회용 메일")
        String reason,
        @Schema(description = "이 날짜(서비스 시간대)까지 차단. 없으면 계속 차단", example = "2026-12-31")
        LocalDate expiresOn
) {
    public EmailDomainBlockRequest {
        domains = domains == null ? null : domains.strip();
        reason = Codes.optional(reason);
    }
}
