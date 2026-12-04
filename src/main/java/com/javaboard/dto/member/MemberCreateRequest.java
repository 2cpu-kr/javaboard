package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Locale;

@Schema(description = "회원 수동 등록 요청")
public record MemberCreateRequest(
        @NotBlank
        @Pattern(regexp = AccountRules.USERNAME_PATTERN, message = AccountRules.USERNAME_MESSAGE)
        @Schema(description = "로그인 아이디. 앞뒤 공백을 제거하고 소문자로 변환합니다.", example = "member01")
        String username,
        @NotNull
        @Pattern(regexp = AccountRules.PASSWORD_PATTERN, message = AccountRules.PASSWORD_MESSAGE)
        @Schema(description = "비밀번호. 저장 시 BCrypt로 암호화합니다.", example = "S3cure!pass", accessMode = Schema.AccessMode.WRITE_ONLY)
        String password,
        @NotBlank @Email(message = "올바른 이메일 형식이 아닙니다.") @Size(max = 120)
        @Schema(description = "이메일. 앞뒤 공백을 제거하고 소문자로 변환합니다.", example = "member01@example.com")
        String email,
        @NotBlank @Size(min = 2, max = 30, message = "닉네임은 2~30자여야 합니다.")
        @Schema(description = "닉네임. 앞뒤 공백을 제거합니다.", example = "회원01")
        String nickname,
        @Size(max = 20)
        @Schema(description = "부여할 회원그룹 코드(활성 그룹만). 비우면 그룹 없이 등록합니다.", example = "[\"COMPANY\", \"SELLER\"]")
        List<@NotBlank String> groupCodes
) {
    public MemberCreateRequest {
        if (username != null) {
            username = username.strip().toLowerCase(Locale.ROOT);
        }
        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
        if (nickname != null) {
            nickname = nickname.strip();
        }
        groupCodes = groupCodes == null ? List.of() : List.copyOf(groupCodes);
    }

    /** Never expose the password in logs or exception messages. */
    @Override
    public String toString() {
        return "MemberCreateRequest[username=" + username + ", email=" + email + ", nickname=" + nickname
                + ", groupCodes=" + groupCodes + "]";
    }
}
