package com.javaboard.service.acl.subject;

import com.javaboard.domain.security.AclSubjectType;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Every active signed-in member ({@code MEMBERS}). */
@Component
@Order(20)
class MembersSubjectSource extends AllSubjectSource {

    MembersSubjectSource() {
        super(AclSubjectType.MEMBERS, "모든 회원");
    }

    @Override
    boolean includes(Long activeMemberId) {
        return activeMemberId != null;
    }
}
