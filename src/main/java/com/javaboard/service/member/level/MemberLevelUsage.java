package com.javaboard.service.member.level;

import java.util.Optional;

/**
 * Something that uses member levels and stops the highest level from being lowered below it (members at a level,
 * board rules for a level...). Each module that keeps levels provides one bean; lowering is refused, with every
 * answer shown, until the administrator has moved them.
 */
public interface MemberLevelUsage {

    /** What uses a level above {@code highest}, e.g. "레벨 6 이상 회원 3명"; empty when nothing does. */
    Optional<String> above(int highest);
}
