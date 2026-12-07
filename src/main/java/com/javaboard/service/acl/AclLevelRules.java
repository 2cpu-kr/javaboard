package com.javaboard.service.acl;

import com.javaboard.domain.security.AclSubjectType;
import com.javaboard.repository.security.AclPolicyRepository;
import com.javaboard.service.member.level.MemberLevelUsage;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Permission rules (boards, groups...) granted to a level above the asked highest level. */
@Component
class AclLevelRules implements MemberLevelUsage {

    private final AclPolicyRepository rules;

    AclLevelRules(AclPolicyRepository rules) {
        this.rules = rules;
    }

    @Override
    public Optional<String> above(int highest) {
        long count = rules.findBySubjectType(AclSubjectType.LEVEL).stream()
                .filter(rule -> level(rule.getSubjectKey()) > highest).count();
        return count == 0 ? Optional.empty()
                : Optional.of("레벨 " + (highest + 1) + " 이상 권한 규칙 " + count + "개");
    }

    private static int level(String key) {
        try {
            return Integer.parseInt(key);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
