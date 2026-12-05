package com.javaboard.security.acl;

import com.javaboard.domain.security.AclPolicy;
import com.javaboard.domain.security.AclSubjectType;

/** Who a rule is about: {@code acl_policies.subject_type} + {@code subject_key}. */
public record AclSubject(AclSubjectType type, String key) {

    public static final AclSubject EVERYONE = new AclSubject(AclSubjectType.EVERYONE, AclSubjectType.ALL_KEY);
    public static final AclSubject MEMBERS = new AclSubject(AclSubjectType.MEMBERS, AclSubjectType.ALL_KEY);

    public static AclSubject user(Long userId) {
        return new AclSubject(AclSubjectType.USER, String.valueOf(userId));
    }

    public static AclSubject group(String code) {
        return new AclSubject(AclSubjectType.GROUP, code);
    }

    public static AclSubject admin(Long adminUserId) {
        return new AclSubject(AclSubjectType.ADMIN, String.valueOf(adminUserId));
    }

    public static AclSubject of(AclPolicy rule) {
        return new AclSubject(rule.getSubjectType(), rule.getSubjectKey());
    }
}
