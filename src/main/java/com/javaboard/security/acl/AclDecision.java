package com.javaboard.security.acl;

import com.javaboard.domain.security.AclEffect;
import com.javaboard.domain.security.AclPolicy;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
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
        return deciding(rules, subjects).map(rule -> rule.getEffect() == AclEffect.ALLOW).orElse(false);
    }

    /**
     * The rule that decides (a DENY among the smallest priority's rules about the subjects, else one of its ALLOWs),
     * or empty when no rule is about them (denied); shown as the reason on the permission overview.
     */
    public static Optional<AclPolicy> deciding(Collection<AclPolicy> rules, Set<AclSubject> subjects) {
        var matching = rules.stream().filter(rule -> subjects.contains(AclSubject.of(rule))).toList();
        if (matching.isEmpty()) {
            return Optional.empty();
        }
        int top = matching.stream().map(AclPolicy::getPriority).min(Comparator.naturalOrder()).orElseThrow();
        var decisive = matching.stream().filter(rule -> rule.getPriority() == top).toList();
        return decisive.stream().filter(rule -> rule.getEffect() == AclEffect.DENY).findFirst()
                .or(() -> decisive.stream().findFirst());
    }
}
