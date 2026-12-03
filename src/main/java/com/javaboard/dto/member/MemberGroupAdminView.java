package com.javaboard.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One group in the member group management list.
 *
 * @param memberCount members (including withdrawn ones) that hold the group; a group with members cannot be deleted
 */
@Schema(description = "회원그룹 관리 항목")
public record MemberGroupAdminView(Long id, String code, String name, String description, boolean active,
                                   long memberCount, String createdAt) {
}
