package com.javaboard.dto.acl;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Every permission allowed on one resource, replacing the current ones (e.g. the checked boxes of a permission
 * table). An empty list removes them, and the resource then follows its parent's rules.
 */
public record AclRulesRequest(
        @NotNull(message = "권한 목록을 입력하세요.") @Size(max = 2000, message = "권한이 너무 많습니다.")
        List<@Valid @NotNull AclGrantRequest> grants) {
}
