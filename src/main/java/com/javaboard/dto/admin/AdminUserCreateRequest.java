package com.javaboard.dto.admin;

import com.javaboard.dto.common.AccountRules;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

@Schema(description = "신규 관리자 계정 등록 요청. 새 계정은 ADMIN 역할로 만들어집니다.")
public record AdminUserCreateRequest(
        @NotBlank
        @Pattern(regexp = AccountRules.USERNAME_PATTERN, message = AccountRules.USERNAME_MESSAGE)
        @Schema(description = "로그인 아이디. 앞뒤 공백을 제거하고 소문자로 변환합니다.", example = "manager01")
        String username,
        @NotNull
        @Pattern(regexp = AccountRules.PASSWORD_PATTERN, message = AccountRules.PASSWORD_MESSAGE)
        @Schema(description = "비밀번호. 저장 시 BCrypt로 암호화합니다.", example = "S3cure!pass", accessMode = Schema.AccessMode.WRITE_ONLY)
        String password,
        @NotBlank @Email(message = "올바른 이메일 형식이 아닙니다.") @Size(max = 120)
        @Schema(description = "이메일. 앞뒤 공백을 제거하고 소문자로 변환합니다.", example = "manager01@example.com")
        String email
) {
    public AdminUserCreateRequest {
        if (username != null) {
            username = username.strip().toLowerCase(Locale.ROOT);
        }
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    /** Never expose the password in logs or exception messages. */
    @Override
    public String toString() {
        return "AdminUserCreateRequest[username=" + username + ", email=" + email + "]";
    }
}
