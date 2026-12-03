package com.javaboard.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A group shown on a member.
 *
 * @param active false when the group was deactivated; the member keeps it, but it can no longer be assigned
 */
@Schema(description = "회원그룹")
public record MemberGroupView(
        Long id,
        @Schema(example = "COMPANY") String code,
        @Schema(example = "기업회원") String name,
        boolean active) {
}
