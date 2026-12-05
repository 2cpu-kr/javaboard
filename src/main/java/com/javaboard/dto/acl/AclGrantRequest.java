package com.javaboard.dto.acl;

import com.javaboard.domain.security.AclPermission;
import com.javaboard.domain.security.AclSubjectType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** One allowed permission for one subject, e.g. GROUP {@code VIP} may WRITE. */
public record AclGrantRequest(
        @NotNull(message = "대상 종류를 입력하세요.") AclSubjectType subjectType,
        @NotBlank(message = "대상을 입력하세요.") @Size(max = 100, message = "대상은 100자 이하로 입력하세요.") String subjectKey,
        @NotNull(message = "권한을 입력하세요.") AclPermission permission) {
}
