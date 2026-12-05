package com.javaboard.service.acl.subject;

import com.javaboard.domain.security.AclSubjectType;
import com.javaboard.security.acl.AclSubject;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Every {@link AclSubjectSource} bean, in table order; startup fails when two answer for the same kind. */
@Component
public class AclSubjectSources {

    private final List<AclSubjectSource> sources;
    private final Set<AclSubjectType> types;

    public AclSubjectSources(List<AclSubjectSource> sources) {
        this.sources = List.copyOf(sources);
        var found = EnumSet.noneOf(AclSubjectType.class);
        for (var source : sources) {
            if (!found.add(source.type())) {
                throw new IllegalStateException("Two ACL subject sources for " + source.type());
            }
        }
        this.types = Set.copyOf(found);
    }

    /** In table order. */
    public List<AclSubjectSource> all() {
        return sources;
    }

    public Optional<AclSubjectSource> find(AclSubjectType type) {
        return sources.stream().filter(source -> source.type() == type).findFirst();
    }

    /** The kinds member resources can be granted to. */
    public Set<AclSubjectType> types() {
        return types;
    }

    /** Every subject the requester counts as, from every kind. */
    public Set<AclSubject> subjectsOf(Long activeMemberId) {
        var subjects = new HashSet<AclSubject>();
        sources.forEach(source -> subjects.addAll(source.subjectsOf(activeMemberId)));
        return Set.copyOf(subjects);
    }
}
