package com.javaboard.domain.security;

/** Values of {@code acl_policies.effect}. At the same priority, DENY wins over ALLOW. */
public enum AclEffect {
    ALLOW,
    DENY
}
