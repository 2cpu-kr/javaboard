package com.javaboard.service.acl.subject;

import com.javaboard.domain.security.AclSubjectType;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Everyone, signed in or not ({@code EVERYONE}). */
@Component
@Order(10)
class EveryoneSubjectSource extends AllSubjectSource {

    EveryoneSubjectSource() {
        super(AclSubjectType.EVERYONE, "모든 방문자");
    }

    @Override
    boolean includes(Long activeMemberId) {
        return true;
    }
}
