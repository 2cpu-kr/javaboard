package com.javaboard.dto.member.level;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One member level on the admin levels page.
 *
 * @param iconFile stored icon name, {@code null} for none
 * @param iconUrl  where the icon is served, {@code null} for none
 * @param members  members (not administrators) at this level
 */
@Schema(description = "회원 레벨")
public record MemberLevelView(int level, String name, String iconFile, String iconUrl, long members) {
}
