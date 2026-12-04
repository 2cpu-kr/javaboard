package com.javaboard.service.member;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AuditRecorder;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Permanently deletes withdrawn members. What happens to each module's rows that point at the member (deleted, or
 * kept with the link cleared) is up to that module's {@link MemberDataCleaner}. Cannot be undone; the username,
 * email and nickname become free again.
 */
@Service
public class MemberPurgeService {

    private final MemberLookup members;
    private final UserRepository userRepository;
    private final List<MemberDataCleaner> cleaners;
    private final CurrentAdmin currentAdmin;
    private final AuditRecorder auditRecorder;
    private final EntityManager entityManager;

    public MemberPurgeService(MemberLookup members, UserRepository userRepository, List<MemberDataCleaner> cleaners,
                              CurrentAdmin currentAdmin, AuditRecorder auditRecorder, EntityManager entityManager) {
        this.members = members;
        this.userRepository = userRepository;
        this.cleaners = cleaners;
        this.currentAdmin = currentAdmin;
        this.auditRecorder = auditRecorder;
        this.entityManager = entityManager;
    }

    @Transactional
    public void purge(Long memberId) {
        currentAdmin.require();
        var user = members.require(memberId);
        if (user.getStatus() != MemberStatus.WITHDRAWN) {
            throw new BusinessException(HttpStatus.CONFLICT, "탈퇴 처리된 회원만 완전 삭제할 수 있습니다. 먼저 회원 관리에서 삭제하세요.");
        }

        var id = user.getId();
        // Bulk statements bypass the persistence context, so write pending changes first.
        entityManager.flush();
        cleaners.forEach(cleaner -> cleaner.clean(id));
        userRepository.delete(user);

        auditRecorder.recordAdminAction(AuditAction.MEMBER_PURGE, String.valueOf(id));
    }
}
