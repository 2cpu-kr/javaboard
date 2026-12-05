package com.javaboard.service.acl.subject;

import com.javaboard.domain.security.AclSubjectType;
import com.javaboard.security.acl.AclSubject;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/** A kind with a single subject standing for everyone of it (key {@code *}), always shown as one table row. */
abstract class AllSubjectSource implements AclSubjectSource {

    private final AclSubject subject;
    private final String label;

    AllSubjectSource(AclSubjectType type, String label) {
        this.subject = new AclSubject(type, AclSubjectType.ALL_KEY);
        this.label = label;
    }

    /** Whether the requester counts as this subject. */
    abstract boolean includes(Long activeMemberId);

    @Override
    public AclSubjectType type() {
        return subject.type();
    }

    @Override
    public Set<AclSubject> subjectsOf(Long activeMemberId) {
        return includes(activeMemberId) ? Set.of(subject) : Set.of();
    }

    @Override
    public Set<String> existingKeys(Collection<String> keys) {
        return keys.contains(AclSubjectType.ALL_KEY) ? Set.of(AclSubjectType.ALL_KEY) : Set.of();
    }

    @Override
    public Map<String, String> rows(Collection<String> keysWithRules) {
        return Map.of(AclSubjectType.ALL_KEY, label);
    }
}
