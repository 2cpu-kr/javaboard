package com.javaboard.dto.admin;

import com.javaboard.dto.common.AccountRules;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

@Schema(description = "관리자 계정 수정 요청. 아이디와 역할은 바꿀 수 없습니다.")
public record AdminUserUpdateRequest(
        @NotBlank @Email(message = "올바른 이메일 형식이 아닙니다.") @Size(max = 120)
        @Schema(description = "이메일. 앞뒤 공백을 제거하고 소문자로 변환합니다.", example = "manager01@example.com")
        String email,
        @Pattern(regexp = AccountRules.PASSWORD_PATTERN, message = AccountRules.PASSWORD_MESSAGE)
        @Schema(description = "새 비밀번호. 비우거나 생략하면 기존 비밀번호를 유지합니다.", example = "N3w!password",
                accessMode = Schema.AccessMode.WRITE_ONLY, nullable = true)
        String password
) {
    public AdminUserUpdateRequest {
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
        if (password != null && password.isEmpty()) {
            password = null;
        }
    }

    /** Never expose the password in logs or exception messages. */
    @Override
    public String toString() {
        return "AdminUserUpdateRequest[email=" + email + ", passwordChanged=" + (password != null) + "]";
    }
}
