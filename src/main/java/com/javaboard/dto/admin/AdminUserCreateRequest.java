package com.javaboard.dto.admin;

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
        @Pattern(regexp = "^[a-z0-9][a-z0-9._-]{3,49}$",
                message = "아이디는 영문 소문자 또는 숫자로 시작하고, 영문 소문자·숫자·점·밑줄·하이픈으로 4~50자여야 합니다.")
        @Schema(description = "로그인 아이디. 앞뒤 공백을 제거하고 소문자로 변환합니다.", example = "manager01")
        String username,
        @NotNull
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[\\x21-\\x2F\\x3A-\\x40\\x5B-\\x60\\x7B-\\x7E])[\\x21-\\x7E]{8,72}$",
                message = "비밀번호는 공백 없이 8~72자로, 영문·숫자·특수문자를 각각 1자 이상 포함해야 합니다.")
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
