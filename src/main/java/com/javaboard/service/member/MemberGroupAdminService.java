package com.javaboard.service.member;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.security.UserGroup;
import com.javaboard.dto.member.MemberGroupAdminView;
import com.javaboard.dto.member.MemberGroupCreateRequest;
import com.javaboard.dto.member.MemberGroupUpdateRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.security.UserGroupMemberRepository;
import com.javaboard.repository.security.UserGroupRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.settings.DisplayTime;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Member group definitions ({@code user_groups}), managed by any administrator. The code is fixed once created;
 * the name, description and active flag can change. A group can be deleted only while no member holds it;
 * deactivating keeps existing memberships but stops new assignments. Deleting also removes the ACL rules that name
 * the group. Every change is audited in the same transaction.
 */
@Service
public class MemberGroupAdminService {


    private final UserGroupRepository groupRepository;
    private final UserGroupMemberRepository membershipRepository;
    private final CurrentAdmin currentAdmin;
    private final AdminAccessLogService auditService;
    private final EntityManager entityManager;
    private final DisplayTime displayTime;

    public MemberGroupAdminService(UserGroupRepository groupRepository, UserGroupMemberRepository membershipRepository,
                                   CurrentAdmin currentAdmin, AdminAccessLogService auditService,
                                   EntityManager entityManager, DisplayTime displayTime) {
        this.groupRepository = groupRepository;
        this.membershipRepository = membershipRepository;
        this.currentAdmin = currentAdmin;
        this.auditService = auditService;
        this.entityManager = entityManager;
        this.displayTime = displayTime;
    }

    /** All groups, active or not, oldest first, with their member counts. */
    @Transactional(readOnly = true)
    public List<MemberGroupAdminView> findAll() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : membershipRepository.countMembersByGroup()) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return groupRepository.findAllByOrderByIdAsc().stream()
                .map(group -> toView(group, counts.getOrDefault(group.getId(), 0L))).toList();
    }

    @Transactional
    public MemberGroupAdminView create(MemberGroupCreateRequest request) {
        currentAdmin.require();
        if (groupRepository.existsByCode(request.code())) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 그룹 코드입니다.");
        }
        if (groupRepository.existsByName(request.name())) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 그룹 이름입니다.");
        }
        var group = groupRepository.save(new UserGroup(request.code(), request.name(), request.description()));
        auditService.recordAdminAction(AuditAction.GROUP_CREATE, String.valueOf(group.getId()));
        return toView(group, 0);
    }

    @Transactional
    public MemberGroupAdminView update(Long groupId, MemberGroupUpdateRequest request) {
        currentAdmin.require();
        var group = find(groupId);
        if (groupRepository.existsByNameAndIdNot(request.name(), groupId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 그룹 이름입니다.");
        }
        group.setName(request.name());
        group.setDescription(request.description());
        group.setIsActive(request.active());
        auditService.recordAdminAction(AuditAction.GROUP_UPDATE, String.valueOf(group.getId()));
        return toView(group, memberCount(groupId));
    }

    @Transactional
    public void delete(Long groupId) {
        currentAdmin.require();
        var group = find(groupId);
        if (membershipRepository.existsByGroup_Id(groupId)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "소속 회원이 있는 그룹은 삭제할 수 없습니다. 회원에게서 그룹을 먼저 빼거나 비활성으로 바꾸세요.");
        }
        // ACL rules name groups by code, which can be registered again later; drop them with the group.
        entityManager.createQuery("delete from AclPolicy a where a.subjectType = :type and a.subjectKey = :code")
                .setParameter("type", "GROUP")
                .setParameter("code", group.getCode())
                .executeUpdate();
        groupRepository.delete(group);
        auditService.recordAdminAction(AuditAction.GROUP_DELETE, String.valueOf(groupId));
    }

    private UserGroup find(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원그룹을 찾을 수 없습니다."));
    }

    private long memberCount(Long groupId) {
        return membershipRepository.countMembersByGroup().stream()
                .filter(row -> groupId.equals(row[0])).mapToLong(row -> (Long) row[1]).findFirst().orElse(0L);
    }

    private MemberGroupAdminView toView(UserGroup group, long memberCount) {
        return new MemberGroupAdminView(group.getId(), group.getCode(), group.getName(), group.getDescription(),
                Boolean.TRUE.equals(group.getIsActive()), memberCount,
                displayTime.format(group.getCreatedAt()));
    }
}
