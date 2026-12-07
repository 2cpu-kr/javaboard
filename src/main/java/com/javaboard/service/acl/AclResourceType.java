package com.javaboard.service.acl;

import com.javaboard.domain.security.AclPermission;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A kind of member resource that access rules can be set on (e.g. {@code BOARD_GROUP}, {@code BOARD}). Each module
 * declares its kinds as beans; {@link AclResourceTypes} collects them, so a new kind needs no change elsewhere.
 */
public interface AclResourceType {

    /** The {@code acl_policies.resource_type} value, e.g. {@code BOARD}. */
    String type();

    /** The name of these resources on the permission overview (권한 관리), e.g. {@code 게시판}. */
    default String label() {
        return type();
    }

    /**
     * Every resource of this kind in display order with its parent, for the permission overview; empty when these
     * resources are not listed there. One query for all.
     */
    default List<AclResourceEntry> entries() {
        return List.of();
    }

    /** The admin menu whose MANAGE permission allows changing the rules of these resources. */
    String adminMenu();

    /** The permissions that make sense on these resources, in the order a permission table shows them. */
    default List<AclPermission> permissions() {
        return List.of(AclPermission.READ, AclPermission.WRITE, AclPermission.DELETE);
    }

    /** Whether a resource with this key exists (rules are only saved for existing resources). */
    boolean exists(String key);

    /**
     * The resource whose rules apply while this one has no rules at all (e.g. a board's group), or empty for a
     * top-level resource.
     */
    default Optional<AclResourceRef> parentOf(String key) {
        return Optional.empty();
    }

    /**
     * The parents of several resources at once, by key (keys without a parent left out). Override it when finding a
     * parent costs a query, so a list of resources is resolved in one.
     */
    default Map<String, AclResourceRef> parentsOf(Collection<String> keys) {
        var parents = new HashMap<String, AclResourceRef>();
        keys.forEach(key -> parentOf(key).ifPresent(parent -> parents.put(key, parent)));
        return parents;
    }
}
