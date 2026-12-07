package com.javaboard.repository.security;

import com.javaboard.domain.security.AclPolicy;
import com.javaboard.domain.security.AclSubjectType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface AclPolicyRepository extends JpaRepository<AclPolicy, Long> {

    List<AclPolicy> findByResourceTypeAndResourceKey(String resourceType, String resourceKey);

    /** Every rule on several resources of one kind (a list page's worth of keys). */
    List<AclPolicy> findByResourceTypeAndResourceKeyIn(String resourceType, Collection<String> resourceKeys);

    /** Every rule of one subject kind (e.g. the level rules, when the highest level is lowered). */
    List<AclPolicy> findBySubjectType(AclSubjectType subjectType);

    /** The rules about one subject on one kind of resource (e.g. an administrator's admin menus). */
    List<AclPolicy> findByResourceTypeAndSubjectTypeAndSubjectKey(String resourceType, AclSubjectType subjectType,
                                                                  String subjectKey);

    /** Removes every rule about a subject that is gone (a purged member, a deleted group or administrator). */
    @Modifying
    @Query("delete from AclPolicy a where a.subjectType = :subjectType and a.subjectKey = :subjectKey")
    void deleteBySubject(AclSubjectType subjectType, String subjectKey);

    @Modifying
    @Query("delete from AclPolicy a where a.resourceType = :resourceType and a.resourceKey = :resourceKey")
    void deleteByResource(String resourceType, String resourceKey);

    /** The keys among {@code resourceKeys} that have any rule of their own. */
    @Query("select distinct a.resourceKey from AclPolicy a where a.resourceType = :resourceType and a.resourceKey in :resourceKeys")
    List<String> findKeysWithRules(String resourceType, Collection<String> resourceKeys);

    /**
     * Saves what an admin screen sends: {@code replaced} (the screen-managed rules among {@code current}, see {@link
     * AclPolicy#isDefaultAllow()}) give way to {@code wanted}; the other rules in {@code current} are kept, and a
     * wanted rule clashing with a kept one ({@link AclPolicy#sameRuleAs}) is left out. Returns what was saved.
     */
    default List<AclPolicy> replaceDefaultAllow(List<AclPolicy> current, List<AclPolicy> replaced, List<AclPolicy> wanted) {
        // By id in one IN list: deleteAllInBatch(entities) writes one OR term per rule, too long for big tables.
        deleteAllByIdInBatch(replaced.stream().map(AclPolicy::getId).toList());
        flush();
        var kept = current.stream().filter(rule -> !replaced.contains(rule)).toList();
        return saveAll(wanted.stream().filter(rule -> kept.stream().noneMatch(rule::sameRuleAs)).toList());
    }

    /** {@link #replaceDefaultAllow(List, List, List)} replacing every screen-managed rule among {@code current}. */
    default List<AclPolicy> replaceDefaultAllow(List<AclPolicy> current, List<AclPolicy> wanted) {
        return replaceDefaultAllow(current, current.stream().filter(AclPolicy::isDefaultAllow).toList(), wanted);
    }
}
