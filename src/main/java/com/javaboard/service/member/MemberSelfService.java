package com.javaboard.service.member;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserGroupMember;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.dto.member.MemberProfileView;
import com.javaboard.dto.member.ProfileForm;
import com.javaboard.dto.member.RegisterForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserGroupRepository;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.settings.DisplayTime;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * What members do with their own account: sign up, change their profile and withdraw. Changes made by
 * administrators are {@link MemberAdminService}. Every change is audited in the same transaction, with the member as
 * actor and target.
 */
@Service
public class MemberSelfService {

    /**
     * New members join this group when an administrator has created it and it is active; otherwise they join none.
     * Groups are never created here (administrators define them all).
     */
    public static final String SIGNUP_GROUP_CODE = "INDIVIDUAL";
    public static final String WRONG_PASSWORD = "비밀번호가 올바르지 않습니다.";

    private final AccountService accountService;
    private final MemberLookup members;
    private final UserProfileRepository profileRepository;
    private final UserGroupRepository groupRepository;
    private final AuditRecorder auditRecorder;
    private final EntityManager entityManager;
    private final DisplayTime displayTime;

    public MemberSelfService(AccountService accountService, MemberLookup members, UserProfileRepository profileRepository,
                             UserGroupRepository groupRepository, AuditRecorder auditRecorder,
                             EntityManager entityManager, DisplayTime displayTime) {
        this.accountService = accountService;
        this.members = members;
        this.profileRepository = profileRepository;
        this.groupRepository = groupRepository;
        this.auditRecorder = auditRecorder;
        this.entityManager = entityManager;
        this.displayTime = displayTime;
    }

    /**
     * Creates an ACTIVE member. Usernames, emails and nicknames of withdrawn accounts stay taken, so a withdrawn
     * member cannot sign up again with them (409 with the field that is taken).
     */
    @Transactional
    public User register(RegisterForm form) {
        var account = accountService.create(form.getUsername(), form.getPassword(), form.getNickname(), form.getEmail(),
                AccountService.NICKNAME_TAKEN);
        var user = account.user();
        // Memberships use the user's id as part of their key, so persist them instead of merging.
        groupRepository.findAllByCodeInAndIsActiveTrue(List.of(SIGNUP_GROUP_CODE))
                .forEach(group -> entityManager.persist(new UserGroupMember(user, group)));
        auditRecorder.recordMemberAction(AuditAction.MEMBER_REGISTER, user);
        return user;
    }

    @Transactional(readOnly = true)
    public MemberProfileView profile(Long userId) {
        var user = requireActive(userId);
        var profile = requireProfile(user);
        return new MemberProfileView(user.getUsername(), profile.getNickname(), profile.getEmail(),
                displayTime.format(user.getCreatedAt()));
    }

    /**
     * Saves the nickname, email and (when given) a new password after checking the current password. Other sessions
     * of the member end when the password changes; this one stays signed in. Nothing is audited when nothing changed.
     */
    @Transactional
    public void updateProfile(Long userId, ProfileForm form) {
        var user = requireActive(userId);
        requirePassword(user, form.getCurrentPassword(), "currentPassword");
        var profile = requireProfile(user);
        boolean changed = accountService.changeNickname(profile, form.getNickname());
        changed |= accountService.changeEmail(profile, form.getEmail());
        if (form.getNewPassword() != null) {
            accountService.changePassword(user, form.getNewPassword());
            changed = true;
        }
        if (changed) {
            auditRecorder.recordMemberAction(AuditAction.MEMBER_UPDATE, user);
        }
    }

    /**
     * Withdraws the member after checking the password (soft delete): the account turns WITHDRAWN, can no longer sign
     * in, and its sessions end. The data stays until an administrator purges it.
     */
    @Transactional
    public void withdraw(Long userId, String password) {
        var user = requireActive(userId);
        requirePassword(user, password, "password");
        user.setStatus(MemberStatus.WITHDRAWN);
        user.setWithdrawnAt(Instant.now());
        auditRecorder.recordMemberAction(AuditAction.MEMBER_WITHDRAW, user);
    }

    /** The signed-in member; administrators (404) and accounts that are no longer active (403) are refused. */
    private User requireActive(Long userId) {
        var user = members.require(userId);
        if (user.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "사용할 수 없는 계정입니다.");
        }
        return user;
    }

    private UserProfile requireProfile(User user) {
        return profileRepository.findById(user.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."));
    }

    private void requirePassword(User user, String rawPassword, String field) {
        if (!accountService.passwordMatches(user, rawPassword)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, field, WRONG_PASSWORD);
        }
    }
}
