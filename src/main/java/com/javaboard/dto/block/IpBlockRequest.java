package com.javaboard.dto.block;

import com.javaboard.dto.common.Codes;
import com.javaboard.dto.common.PlainText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "IP 차단 등록·수정 요청")
public record IpBlockRequest(
        @NotBlank(message = "차단할 IP 주소를 입력하세요.") @Size(max = 40, message = "IP 주소가 너무 깁니다.")
        @Schema(description = "IPv4 주소 또는 대역. /32(또는 대역 없음)는 그 주소 하나, /24는 앞 세 자리가 같은 256개. "
                + "주소는 대역의 첫 주소로 저장합니다(192.168.1.1/24 → 192.168.1.0/24).", example = "192.168.1.0/24")
        String address,
        @Size(max = 255, message = "사유는 255자 이하여야 합니다.")
        @PlainText(message = "사유에 줄바꿈이나 제어 문자는 넣을 수 없습니다.")
        @Schema(description = "관리용 메모", example = "게시판 긁어가는 봇")
        String reason,
        @Schema(description = "이 날짜(서비스 시간대)까지 차단. 없으면 계속 차단", example = "2026-12-31")
        LocalDate expiresOn
) {
    public IpBlockRequest {
        address = address == null ? null : address.strip();
        reason = Codes.optional(reason);
    }
}
