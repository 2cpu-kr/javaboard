package com.javaboard.service.member.level;

import com.javaboard.repository.member.UserRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Members (withdrawn ones included) whose level is above the asked highest level. */
@Component
class MembersAboveLevel implements MemberLevelUsage {

    private final UserRepository users;

    MembersAboveLevel(UserRepository users) {
        this.users = users;
    }

    @Override
    public Optional<String> above(int highest) {
        long count = users.countMembersByLevel().stream().filter(row -> ((Number) row[0]).intValue() > highest)
                .mapToLong(row -> ((Number) row[1]).longValue()).sum();
        return count == 0 ? Optional.empty()
                : Optional.of("레벨 " + (highest + 1) + " 이상 회원 " + count + "명");
    }
}
