package com.javaboard.security.acl;

import com.javaboard.security.acl.AclDecision;
import com.javaboard.security.acl.AclSubject;
import com.javaboard.domain.security.AclEffect;
import com.javaboard.domain.security.AclPolicy;

import java.util.Collection;
import java.util.Comparator;
import java.util.Set;

/**
 * How a set of rules on one resource and action answers for a subject set: among the rules about any of the
 * subjects, the smallest priority decides, and DENY wins over ALLOW at the same priority. No rule about the
 * subjects denies. Shared by member resources and admin menus.
 */
public final class AclDecision {

    private AclDecision() {
    }

    public static boolean allows(Collection<AclPolicy> rules, Set<AclSubject> subjects) {
        var matching = rules.stream().filter(rule -> subjects.contains(AclSubject.of(rule))).toList();
        if (matching.isEmpty()) {
            return false;
        }
        int top = matching.stream().map(AclPolicy::getPriority).min(Comparator.naturalOrder()).orElseThrow();
        return matching.stream().filter(rule -> rule.getPriority() == top)
                .noneMatch(rule -> rule.getEffect() == AclEffect.DENY);
    }
}
