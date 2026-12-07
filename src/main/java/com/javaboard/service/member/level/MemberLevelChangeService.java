package com.javaboard.service.member.level;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.dto.member.MemberView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.member.MemberLookup;
import com.javaboard.service.member.MemberViews;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Administrators setting members' levels (1 to the highest): one member, or every member at a level or above at once
 * ("레벨 n 이상인 회원을 m으로"). Administrator accounts are never changed (they always count as the highest).
 * Audited in the same transaction; nothing is audited when nothing changed.
 */
@Service
public class MemberLevelChangeService {

    private final MemberLookup members;
    private final UserRepository users;
    private final MemberLevels levels;
    private final CurrentAdmin currentAdmin;
    private final AuditRecorder auditRecorder;
    private final MemberViews views;

    public MemberLevelChangeService(MemberLookup members, UserRepository users, MemberLevels levels,
                                    CurrentAdmin currentAdmin, AuditRecorder auditRecorder, MemberViews views) {
        this.members = members;
        this.users = users;
        this.levels = levels;
        this.currentAdmin = currentAdmin;
        this.auditRecorder = auditRecorder;
        this.views = views;
    }

    @Transactional
    public MemberView change(Long memberId, int level) {
        currentAdmin.require();
        requireInUse("level", level);
        var user = members.requireChangeable(memberId);
        int from = user.getMemberLevel();
        if (from != level) {
            user.changeMemberLevel(level);
            auditRecorder.recordAdminAction(AuditAction.MEMBER_LEVEL_UPDATE, String.valueOf(user.getId()),
                    "from=" + from + ",to=" + level);
        }
        return views.member(user);
    }

    /** Moves every member at {@code from} or above to {@code to}; returns how many changed. */
    @Transactional
    public int changeFrom(int from, int to) {
        currentAdmin.require();
        requireInUse("from", from);
        requireInUse("to", to);
        int changed = users.changeMemberLevels(from, to, Instant.now());
        if (changed > 0) {
            auditRecorder.recordAdminAction(AuditAction.MEMBER_LEVEL_BULK_UPDATE, String.valueOf(from),
                    "from=" + from + ",to=" + to + ",count=" + changed);
        }
        return changed;
    }

    private void requireInUse(String field, int level) {
        if (!levels.inUse(level)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, field,
                    "레벨은 1~" + levels.highest() + " 사이여야 합니다.");
        }
    }
}
