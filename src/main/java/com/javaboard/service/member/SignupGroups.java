package com.javaboard.service.member;

import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserGroupMember;
import com.javaboard.repository.member.UserGroupRepository;
import jakarta.persistence.EntityManager;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The group a new member joins, whether they sign up with a username or through SNS: {@value #CODE} when an
 * administrator has created it and it is active; otherwise none. Groups are never created here (administrators
 * define them all). Joined when the member is created ({@link MemberRegisteredEvent}, same transaction).
 */
@Component
public class SignupGroups {

    public static final String CODE = "INDIVIDUAL";

    private final UserGroupRepository groupRepository;
    private final EntityManager entityManager;

    public SignupGroups(UserGroupRepository groupRepository, EntityManager entityManager) {
        this.groupRepository = groupRepository;
        this.entityManager = entityManager;
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void onRegistered(MemberRegisteredEvent event) {
        var user = entityManager.getReference(User.class, event.userId());
        // Memberships use the user's id as part of their key, so persist them instead of merging.
        groupRepository.findAllByCodeInAndIsActiveTrue(List.of(CODE))
                .forEach(group -> entityManager.persist(new UserGroupMember(user, group)));
    }
}
