package com.javaboard.service.acl;

/**
 * One resource as the permission overview lists it.
 *
 * @param key    its {@code acl_policies.resource_key}
 * @param name   what administrators call it
 * @param parent the resource it follows while it has no rules, or null for a top-level one
 */
public record AclResourceEntry(String key, String name, AclResourceRef parent) {
}
