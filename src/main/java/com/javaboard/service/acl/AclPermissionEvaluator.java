package com.javaboard.service.acl;

import com.javaboard.domain.security.AclPermission;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.Arrays;

/**
 * Lets method security ask the member ACL: {@code @PreAuthorize("hasPermission(#boardId, 'BOARD', 'READ')")}
 * is answered by {@link MemberAclService} for the resource {@code BOARD:<boardId>}. An unknown or missing type or
 * permission name is a typo and fails instead of quietly denying (checked even when the id is missing, which answers
 * no). The one-argument form
 * ({@code hasPermission(object, permission)}) is not used and always answers no.
 */
@Component
public class AclPermissionEvaluator implements PermissionEvaluator {

    private final ObjectProvider<MemberAclService> memberAcl;

    /** Looks the ACL service up on first use: method security builds this evaluator before the services exist. */
    public AclPermissionEvaluator(ObjectProvider<MemberAclService> memberAcl) {
        this.memberAcl = memberAcl;
    }

    @Override
    public boolean hasPermission(Authentication authentication, Object targetDomainObject, Object permission) {
        return false;
    }

    @Override
    public boolean hasPermission(Authentication authentication, Serializable targetId, String targetType,
                                 Object permission) {
        var name = String.valueOf(permission);
        var granted = Arrays.stream(AclPermission.values()).filter(candidate -> candidate.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown ACL permission: " + name));
        var acl = memberAcl.getObject();
        acl.requireType(targetType);
        return targetId != null && acl.hasPermission(authentication, targetType, String.valueOf(targetId), granted);
    }
}
