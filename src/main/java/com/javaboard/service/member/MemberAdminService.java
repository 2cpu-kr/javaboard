package com.javaboard.service.member;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserGroup;
import com.javaboard.domain.member.UserGroupMember;
import com.javaboard.dto.member.MemberCreateRequest;
import com.javaboard.dto.member.MemberView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserGroupMemberRepository;
import com.javaboard.repository.member.UserGroupRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AuditRecorder;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Member changes by administrators: register, change groups, block or unblock, and withdraw (soft delete).
 * Members are {@code users} rows without an {@code admin_users} row; their nickname and email live in
 * {@code user_profiles} and their groups in {@code user_group_members}. Groups are defined by administrators
 * (see {@link MemberGroupAdminService}); a member may hold none. Lists are {@link MemberQueryService}, and purging a
 * withdrawn member for good is {@link MemberPurgeService}. Every change is audited in the same transaction.
 */
@Service
public class MemberAdminService {

    private final MemberLookup members;
    private final UserGroupRepository groupRepository;
    private final UserGroupMemberRepository membershipRepository;
    private final AccountService accountService;
    private final CurrentAdmin currentAdmin;
    private final AuditRecorder auditRecorder;
    private final EntityManager entityManager;
    private final MemberViews views;

    public MemberAdminService(MemberLookup members, UserGroupRepository groupRepository,
                              UserGroupMemberRepository membershipRepository, AccountService accountService,
                              CurrentAdmin currentAdmin, AuditRecorder auditRecorder, EntityManager entityManager,
                              MemberViews views) {
        this.members = members;
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.accountService = accountService;
        this.currentAdmin = currentAdmin;
        this.auditRecorder = auditRecorder;
        this.entityManager = entityManager;
        this.views = views;
    }

    @Transactional
    public MemberView create(MemberCreateRequest request) {
        currentAdmin.require();
        var account = accountService.create(request.username(), request.password(), request.nickname(),
                request.email(), AccountService.NICKNAME_TAKEN);
        // Unknown groups fail the request after the account checks, as before; the transaction rolls back.
        var groups = resolveGroups(new LinkedHashSet<>(request.groupCodes()));
        var user = account.user();
        var profile = account.profile();
        // Memberships use the user's id as part of their key, so persist them instead of merging.
        groups.forEach(group -> entityManager.persist(new UserGroupMember(user, group)));

        auditRecorder.recordAdminAction(AuditAction.MEMBER_CREATE, String.valueOf(user.getId()));
        return views.member(user, profile, groups);
    }

    /**
     * Replaces the member's active groups with the given ones; an empty list removes them all.
     * Memberships of deactivated groups are kept, since they can no longer be chosen in the form.
     */
    @Transactional
    public MemberView updateGroups(Long memberId, List<String> groupCodes) {
        currentAdmin.require();
        var user = findChangeableMember(memberId);
        var groups = resolveGroups(new LinkedHashSet<>(groupCodes));
        Set<Long> wanted = new HashSet<>(groups.stream().map(UserGroup::getId).toList());

        var current = membershipRepository.findAllByUser_IdInOrderByGroup_IdAsc(List.of(user.getId()));
        Set<Long> kept = new HashSet<>();
        List<UserGroup> result = new ArrayList<>();
        for (var membership : current) {
            var group = membership.getGroup();
            if (wanted.contains(group.getId()) || !Boolean.TRUE.equals(group.getIsActive())) {
                kept.add(group.getId());
                result.add(group);
            } else {
                membershipRepository.delete(membership);
            }
        }
        for (var group : groups) {
            if (!kept.contains(group.getId())) {
                entityManager.persist(new UserGroupMember(user, group));
                result.add(group);
            }
        }

        auditRecorder.recordAdminAction(AuditAction.MEMBER_GROUP_UPDATE, String.valueOf(user.getId()));
        return views.member(user, result.stream().sorted(Comparator.comparing(UserGroup::getId)).toList());
    }

    /** Switches the member between ACTIVE and BLOCKED. Blocked members cannot sign in. */
    @Transactional
    public MemberView updateStatus(Long memberId, String status) {
        currentAdmin.require();
        var user = findChangeableMember(memberId);
        var newStatus = MemberStatus.valueOf(status);
        if (newStatus == MemberStatus.WITHDRAWN) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "상태는 ACTIVE 또는 BLOCKED만 지정할 수 있습니다.");
        }
        user.setStatus(newStatus);

        auditRecorder.recordAdminAction(AuditAction.MEMBER_STATUS_UPDATE, String.valueOf(user.getId()));
        return views.member(user);
    }

    /**
     * Deletes a member the soft way: the member is marked WITHDRAWN, can no longer sign in and leaves the
     * member list. The row and its data stay, so the username, email and nickname cannot be reused
     * (which also keeps spammers from signing up again with them). Purging is a separate step.
     */
    @Transactional
    public void withdraw(Long memberId) {
        currentAdmin.require();
        var user = findChangeableMember(memberId);
        user.setStatus(MemberStatus.WITHDRAWN);
        user.setWithdrawnAt(Instant.now());

        auditRecorder.recordAdminAction(AuditAction.MEMBER_DELETE, String.valueOf(user.getId()));
    }

    /** A member that is not an administrator and not withdrawn. */
    private User findChangeableMember(Long memberId) {
        var user = members.require(memberId);
        if (user.getStatus() == MemberStatus.WITHDRAWN) {
            throw new BusinessException(HttpStatus.CONFLICT, "탈퇴한 회원은 변경할 수 없습니다.");
        }
        return user;
    }

    /** The active groups for the codes, in group order; unknown or inactive codes are rejected. */
    private List<UserGroup> resolveGroups(Collection<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        var groups = groupRepository.findAllByCodeInAndIsActiveTrue(codes);
        if (groups.size() != codes.size()) {
            var found = groups.stream().map(UserGroup::getCode).toList();
            var unknown = codes.stream().filter(code -> !found.contains(code)).toList();
            throw new BusinessException(HttpStatus.BAD_REQUEST, "사용할 수 없는 회원그룹입니다: " + String.join(", ", unknown));
        }
        return groups.stream().sorted(Comparator.comparing(UserGroup::getId)).toList();
    }
}
