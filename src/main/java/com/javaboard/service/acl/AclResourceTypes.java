package com.javaboard.service.acl;

import com.javaboard.exception.BusinessException;
import com.javaboard.security.menu.AdminMenuAccess;
import com.javaboard.security.menu.AdminMenuRegistry;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Every {@link AclResourceType} bean, by type. Startup fails for two beans of one type, a type named like the admin
 * menu rules ({@value AdminMenuAccess#RESOURCE_TYPE}), or an {@link AclResourceType#adminMenu()} no admin controller
 * declares, so a typo shows up at once.
 */
@Component
public class AclResourceTypes {

    public static final String NOT_FOUND = "권한을 설정할 수 있는 대상이 아닙니다.";

    private final List<AclResourceType> ordered;
    private final Map<String, AclResourceType> types;
    private final AdminMenuRegistry menus;

    public AclResourceTypes(List<AclResourceType> types, AdminMenuRegistry menus) {
        this.ordered = List.copyOf(types);
        this.types = types.stream().collect(Collectors.toUnmodifiableMap(AclResourceType::type, Function.identity()));
        if (this.types.containsKey(AdminMenuAccess.RESOURCE_TYPE)) {
            throw new IllegalStateException(AdminMenuAccess.RESOURCE_TYPE + " is reserved for admin menu rules");
        }
        this.menus = menus;
    }

    /** Checks the admin menus once the registry has collected them (after every singleton exists). */
    @EventListener(ContextRefreshedEvent.class)
    public void checkAdminMenus() {
        types.values().forEach(type -> menus.require(type.adminMenu()));
    }

    /** Every kind, in bean order. */
    public List<AclResourceType> all() {
        return ordered;
    }

    public Optional<AclResourceType> find(String type) {
        return type == null ? Optional.empty() : Optional.ofNullable(types.get(type));
    }

    /** A registered kind; 404 for an unknown one. */
    public AclResourceType require(String type) {
        return find(type).orElseThrow(AclResourceTypes::notFound);
    }

    /** 404 for a resource that does not exist (or a kind that is not registered). */
    public static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, NOT_FOUND);
    }

    /** The resources whose rules apply while these have none at all, by resource; one call per kind. */
    public Map<AclResourceRef, AclResourceRef> parentsOf(Collection<AclResourceRef> resources) {
        var parents = new HashMap<AclResourceRef, AclResourceRef>();
        resources.stream().collect(Collectors.groupingBy(AclResourceRef::type,
                        Collectors.mapping(AclResourceRef::key, Collectors.toSet())))
                .forEach((kind, keys) -> find(kind).ifPresent(type -> type.parentsOf(keys)
                        .forEach((key, parent) -> parents.put(new AclResourceRef(kind, key), parent))));
        return parents;
    }
}
