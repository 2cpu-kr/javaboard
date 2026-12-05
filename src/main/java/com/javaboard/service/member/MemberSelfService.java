package com.javaboard.service.member;

import com.javaboard.service.wordfilter.WordFilter;
import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.dto.member.MemberProfileView;
import com.javaboard.dto.member.ProfileForm;
import com.javaboard.dto.member.RegisterForm;
import com.javaboard.dto.member.WithdrawForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * What members do with their own account: sign up, change their profile (and a username generated at SNS sign-up)
 * and withdraw. SNS sign-up and links are {@link MemberSocialService}. Changes made by
 * administrators are {@link MemberAdminService}. Every change is audited in the same transaction, with the member as
 * actor and target.
 */
@Service
public class MemberSelfService {

    public static final String WRONG_PASSWORD = "비밀번호가 올바르지 않습니다.";
    public static final String PASSWORD_REQUIRED = "비밀번호를 입력하세요.";
    public static final String CONFIRM_USERNAME = "확인을 위해 아이디를 정확히 입력하세요.";

    private final AccountService accountService;
    private final MemberLookup members;
    private final UserProfileRepository profileRepository;
    private final SignupGroups signupGroups;
    private final AuditRecorder auditRecorder;
    private final DisplayTime displayTime;
    private final WordFilter wordFilter;

    public MemberSelfService(AccountService accountService, MemberLookup members, UserProfileRepository profileRepository,
                             SignupGroups signupGroups, AuditRecorder auditRecorder, DisplayTime displayTime,
                             WordFilter wordFilter) {
        this.accountService = accountService;
        this.members = members;
        this.profileRepository = profileRepository;
        this.signupGroups = signupGroups;
        this.auditRecorder = auditRecorder;
        this.displayTime = displayTime;
        this.wordFilter = wordFilter;
    }

    /**
     * Creates an ACTIVE member. Usernames, emails and nicknames of withdrawn accounts stay taken, so a withdrawn
     * member cannot sign up again with them (409 with the field that is taken).
     */
    @Transactional
    public User register(RegisterForm form) {
        wordFilter.requireAllowedNickname(form.getNickname());
        var account = accountService.create(form.getUsername(), form.getPassword(), form.getNickname(), form.getEmail(),
                AccountService.NICKNAME_TAKEN);
        var user = account.user();
        user.agreeToPolicies(Instant.now());
        signupGroups.join(user);
        auditRecorder.recordMemberAction(AuditAction.MEMBER_REGISTER, user);
        return user;
    }

    @Transactional(readOnly = true)
    public MemberProfileView profile(Long userId) {
        var user = requireActive(userId);
        var profile = requireProfile(user);
        return new MemberProfileView(user.getUsername(), profile.getNickname(), profile.getEmail(),
                displayTime.format(user.getCreatedAt()), user.hasPassword(), Boolean.TRUE.equals(user.getUsernameGenerated()));
    }

    /**
     * Saves the nickname, email and (when given) a new password after checking the current password (or the username,
     * for an account without a password, which gets its first). Other sessions of the member end when the password
     * changes; this one stays signed in. Nothing is audited when nothing changed.
     */
    @Transactional
    public void updateProfile(Long userId, ProfileForm form) {
        var user = requireActive(userId);
        requireIdentity(user, form.getCurrentPassword(), "currentPassword", form.getConfirmUsername(), "confirmUsername");
        var profile = requireProfile(user);
        if (!form.getNickname().equals(profile.getNickname())) {
            // Only a new nickname is checked: a member whose old one became banned can still change other things.
            wordFilter.requireAllowedNickname(form.getNickname());
        }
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
     * Withdraws the member after checking the password, or the username for an account without one (soft delete):
     * the account turns WITHDRAWN, can no longer sign in, and its sessions end. The data (SNS links included) stays
     * until an administrator purges it.
     */
    @Transactional
    public void withdraw(Long userId, WithdrawForm form) {
        var user = requireActive(userId);
        requireIdentity(user, form.getPassword(), "password", form.getWithdrawUsername(), "withdrawUsername");
        user.setStatus(MemberStatus.WITHDRAWN);
        user.setWithdrawnAt(Instant.now());
        auditRecorder.recordMemberAction(AuditAction.MEMBER_WITHDRAW, user);
    }

    /**
     * Replaces the username generated at SNS sign-up with one the member chose; allowed once, and only for such an
     * account. The new username must be free (usernames of withdrawn accounts stay taken).
     */
    @Transactional
    public void changeUsername(Long userId, String username) {
        var user = requireActive(userId);
        accountService.changeGeneratedUsername(user, username);
        auditRecorder.recordMemberAction(AuditAction.MEMBER_USERNAME_CHANGE, user);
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

    /**
     * Confirms a sensitive change: the password, or for an account without one (SNS sign-up) the username typed again
     * (errors go to {@code passwordField} or {@code usernameField}).
     */
    private void requireIdentity(User user, String rawPassword, String passwordField, String confirmUsername,
                                 String usernameField) {
        if (!user.hasPassword()) {
            if (!user.getUsername().equals(confirmUsername)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, usernameField, CONFIRM_USERNAME);
            }
            return;
        }
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, passwordField, PASSWORD_REQUIRED);
        }
        if (!accountService.passwordMatches(user, rawPassword)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, passwordField, WRONG_PASSWORD);
        }
    }
}
