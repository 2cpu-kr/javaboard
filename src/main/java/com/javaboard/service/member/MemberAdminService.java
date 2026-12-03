package com.javaboard.service.member;

import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.domain.security.UserGroup;
import com.javaboard.domain.security.UserGroupMember;
import com.javaboard.dto.member.MemberCreateRequest;
import com.javaboard.dto.member.MemberGroupView;
import com.javaboard.dto.member.MemberView;
import com.javaboard.dto.member.WithdrawnMemberView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.repository.security.UserGroupMemberRepository;
import com.javaboard.repository.security.UserGroupRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.settings.AdminListSettings;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Member management for administrators. Members are {@code users} rows without an {@code admin_users} row;
 * their nickname and email live in {@code user_profiles} and their groups in {@code user_group_members}.
 * Groups are defined by administrators (see {@link MemberGroupAdminService}); a member may hold none.
 * Deleting withdraws the member (soft delete); withdrawn members can then be purged for good.
 * Every change is audited in the same transaction.
 */
@Service
public class MemberAdminService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");
    private static final Sort RECENTLY_WITHDRAWN_FIRST = Sort.by(Sort.Direction.DESC, "withdrawnAt", "id");
    private static final DateTimeFormatter CREATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AdminUserRepository adminUserRepository;
    private final UserGroupRepository groupRepository;
    private final UserGroupMemberRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentAdmin currentAdmin;
    private final AdminAccessLogService auditService;
    private final AdminListSettings listSettings;
    private final EntityManager entityManager;

    public MemberAdminService(UserRepository userRepository, UserProfileRepository profileRepository,
                              AdminUserRepository adminUserRepository, UserGroupRepository groupRepository,
                              UserGroupMemberRepository membershipRepository, PasswordEncoder passwordEncoder,
                              CurrentAdmin currentAdmin, AdminAccessLogService auditService,
                              AdminListSettings listSettings, EntityManager entityManager) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.adminUserRepository = adminUserRepository;
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentAdmin = currentAdmin;
        this.auditService = auditService;
        this.listSettings = listSettings;
        this.entityManager = entityManager;
    }

    /**
     * Members that are not withdrawn, newest first; rows per page come from {@code admin.page_size}.
     * {@code page} is 1-based. Withdrawn members are listed by {@link #findWithdrawnPage(int)}.
     */
    @Transactional(readOnly = true)
    public Page<MemberView> findPage(int page) {
        var users = userRepository.findMembersWithStatusNot(MemberStatus.WITHDRAWN.name(), pageRequest(page));
        var ids = users.getContent().stream().map(User::getId).toList();
        Map<Long, UserProfile> profiles = new HashMap<>();
        profileRepository.findAllById(ids).forEach(profile -> profiles.put(profile.getUserId(), profile));
        var groups = groupsByUser(ids);
        return users.map(user -> toView(user, profiles.get(user.getId()), groups.getOrDefault(user.getId(), List.of())));
    }

    /** Withdrawn members, most recently withdrawn first; paged like {@link #findPage(int)}. */
    @Transactional(readOnly = true)
    public Page<WithdrawnMemberView> findWithdrawnPage(int page) {
        var users = userRepository.findMembersWithStatus(MemberStatus.WITHDRAWN.name(), pageRequest(page, RECENTLY_WITHDRAWN_FIRST));
        Map<Long, UserProfile> profiles = new HashMap<>();
        profileRepository.findAllById(users.getContent().stream().map(User::getId).toList())
                .forEach(profile -> profiles.put(profile.getUserId(), profile));
        return users.map(user -> {
            var profile = profiles.get(user.getId());
            return new WithdrawnMemberView(user.getId(), user.getUsername(),
                    profile != null ? profile.getNickname() : null, profile != null ? profile.getEmail() : null,
                    format(user.getCreatedAt()), format(user.getWithdrawnAt()), format(user.getLastLoginAt()), user.getLastLoginIp());
        });
    }

    /** Active member groups, for the create and edit forms. */
    @Transactional(readOnly = true)
    public List<MemberGroupView> findGroups() {
        return groupRepository.findAllByIsActiveTrueOrderByIdAsc().stream().map(MemberAdminService::toGroupView).toList();
    }

    @Transactional
    public MemberView create(MemberCreateRequest request) {
        currentAdmin.require();
        if (userRepository.findByUsername(request.username()).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
        }
        if (profileRepository.existsByEmail(request.email())) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다.");
        }
        if (profileRepository.existsByNickname(request.nickname())) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다.");
        }
        var groups = resolveGroups(new LinkedHashSet<>(request.groupCodes()));

        var user = userRepository.save(new User(request.username(), passwordEncoder.encode(request.password())));
        var profile = new UserProfile(user, request.nickname());
        profile.setEmail(request.email());
        // The profile and memberships use the user's id as their key, so persist them instead of merging.
        entityManager.persist(profile);
        groups.forEach(group -> entityManager.persist(new UserGroupMember(user, group)));

        auditService.recordAdminAction("MEMBER_CREATE", "POST", "/api/admin/members", "MEMBER", String.valueOf(user.getId()));
        return toView(user, profile, groups);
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

        auditService.recordAdminAction("MEMBER_GROUP_UPDATE", "PATCH", "/api/admin/members/{id}/groups", "MEMBER",
                String.valueOf(user.getId()));
        return toView(user, profileRepository.findById(user.getId()).orElse(null),
                result.stream().sorted(Comparator.comparing(UserGroup::getId)).toList());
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
        user.setStatus(newStatus.name());

        auditService.recordAdminAction("MEMBER_STATUS_UPDATE", "PATCH", "/api/admin/members/{id}/status", "MEMBER",
                String.valueOf(user.getId()));
        return toView(user, profileRepository.findById(user.getId()).orElse(null),
                groupsByUser(List.of(user.getId())).getOrDefault(user.getId(), List.of()));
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
        user.setStatus(MemberStatus.WITHDRAWN.name());
        user.setWithdrawnAt(Instant.now());

        auditService.recordAdminAction("MEMBER_DELETE", "DELETE", "/api/admin/members/{id}", "MEMBER",
                String.valueOf(user.getId()));
    }

    /**
     * Permanently deletes a withdrawn member and the data that belongs only to them: profile, group
     * memberships, email verifications, consents, OAuth links and point history. Audit and visit logs are
     * kept with the member link cleared. The rows are removed explicitly instead of relying on the
     * database's ON DELETE rules, so the behaviour is the same on every database. Cannot be undone; the
     * username, email and nickname become free again.
     */
    @Transactional
    public void purge(Long memberId) {
        currentAdmin.require();
        var user = userRepository.findById(memberId)
                .filter(candidate -> adminUserRepository.findByUser_Id(candidate.getId()).isEmpty())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
        if (!MemberStatus.WITHDRAWN.name().equals(user.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "탈퇴 처리된 회원만 완전 삭제할 수 있습니다. 먼저 회원 관리에서 삭제하세요.");
        }

        var id = user.getId();
        entityManager.flush();
        for (var jpql : List.of(
                "delete from UserGroupMember m where m.user.id = :id",
                "delete from UserProfile p where p.userId = :id",
                "delete from EmailVerification e where e.user.id = :id",
                "delete from UserConsent c where c.user.id = :id",
                "delete from UserOAuthAccount o where o.user.id = :id",
                "delete from PointHistory h where h.user.id = :id",
                "update AdminAccessLog l set l.user = null where l.user.id = :id",
                "update VisitLog v set v.user = null where v.user.id = :id")) {
            entityManager.createQuery(jpql).setParameter("id", id).executeUpdate();
        }
        userRepository.delete(user);

        auditService.recordAdminAction("MEMBER_PURGE", "DELETE", "/api/admin/withdrawn-members/{id}", "MEMBER",
                String.valueOf(id));
    }

    /** A member that is not an administrator and not withdrawn. */
    private User findChangeableMember(Long memberId) {
        var user = userRepository.findById(memberId)
                .filter(candidate -> adminUserRepository.findByUser_Id(candidate.getId()).isEmpty())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
        if (MemberStatus.WITHDRAWN.name().equals(user.getStatus())) {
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

    private Map<Long, List<UserGroup>> groupsByUser(Collection<Long> userIds) {
        Map<Long, List<UserGroup>> groups = new HashMap<>();
        if (userIds.isEmpty()) {
            return groups;
        }
        for (var membership : membershipRepository.findAllByUser_IdInOrderByGroup_IdAsc(userIds)) {
            groups.computeIfAbsent(membership.getId().getUserId(), id -> new ArrayList<>()).add(membership.getGroup());
        }
        return groups;
    }

    private static MemberView toView(User user, UserProfile profile, List<UserGroup> groups) {
        return new MemberView(user.getId(), user.getUsername(),
                profile != null ? profile.getNickname() : null, profile != null ? profile.getEmail() : null,
                groups.stream().map(MemberAdminService::toGroupView).toList(),
                user.getStatus(), format(user.getCreatedAt()), format(user.getLastLoginAt()), user.getLastLoginIp());
    }

    private static String format(Instant time) {
        return time != null ? CREATED_AT_FORMAT.format(time) : null;
    }

    private PageRequest pageRequest(int page) {
        return pageRequest(page, NEWEST_FIRST);
    }

    private PageRequest pageRequest(int page, Sort sort) {
        return PageRequest.of(Math.max(page, 1) - 1, listSettings.pageSize(), sort);
    }

    private static MemberGroupView toGroupView(UserGroup group) {
        return new MemberGroupView(group.getId(), group.getCode(), group.getName(), Boolean.TRUE.equals(group.getIsActive()));
    }
}
