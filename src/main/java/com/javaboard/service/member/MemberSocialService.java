package com.javaboard.service.member;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserOAuthAccount;
import com.javaboard.dto.member.SocialSignupForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserOAuthAccountRepository;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.security.social.SocialProfile;
import com.javaboard.service.audit.AuditRecorder;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * SNS sign-up and links ({@code user_oauth_accounts}): what a provider's answer leads to, signing up with it, and
 * linking or unlinking a member's SNS accounts. One SNS account belongs to one member, and a member links at most one
 * account per provider. Administrators never sign in or link through SNS. Changes are audited in the same transaction
 * with the provider in the detail.
 */
@Service
public class MemberSocialService {

    public static final String IDENTITY_TAKEN = "이미 다른 계정에 연동된 SNS 계정입니다.";
    public static final String PROVIDER_LINKED = "이미 연동된 SNS입니다. 연동을 해제한 뒤 다시 연동하세요.";
    public static final String NOT_LINKED = "연동되지 않은 SNS입니다.";
    public static final String LAST_SIGN_IN_METHOD =
            "로그인할 방법이 없어지므로 해제할 수 없습니다. 비밀번호를 설정하거나 다른 SNS를 연동한 뒤 해제하세요.";

    /** What a provider's answer leads to. */
    public enum Outcome {
        /** The SNS account is linked: sign in as {@code userId}. */
        LINKED,
        /** Not linked, but an account uses the same email ({@code userId}): link after its password. */
        EMAIL_IN_USE,
        /** Nobody: sign up. */
        NEW
    }

    public record Resolution(Outcome outcome, Long userId) {
    }

    private final AccountService accountService;
    private final MemberLookup members;
    private final UserOAuthAccountRepository links;
    private final UserProfileRepository profileRepository;
    private final SignupGroups signupGroups;
    private final AuditRecorder auditRecorder;
    private final Validator validator;

    public MemberSocialService(AccountService accountService, MemberLookup members, UserOAuthAccountRepository links,
                               UserProfileRepository profileRepository, SignupGroups signupGroups,
                               AuditRecorder auditRecorder, Validator validator) {
        this.accountService = accountService;
        this.members = members;
        this.links = links;
        this.profileRepository = profileRepository;
        this.signupGroups = signupGroups;
        this.auditRecorder = auditRecorder;
        this.validator = validator;
    }

    @Transactional(readOnly = true)
    public Resolution resolve(SocialProfile profile) {
        var linked = links.findByProviderAndProviderUserId(profile.provider(), profile.providerUserId());
        if (linked.isPresent()) {
            return new Resolution(Outcome.LINKED, linked.get().getUser().getId());
        }
        var email = new SocialSignupForm(null, profile.email()).getEmail();
        if (email != null) {
            var sameEmail = profileRepository.findByEmail(email);
            if (sameEmail.isPresent()) {
                return new Resolution(Outcome.EMAIL_IN_USE, sameEmail.get().getUserId());
            }
        }
        return new Resolution(Outcome.NEW, null);
    }

    /**
     * Signs up at once when the provider shared a valid email and nickname that are both free; empty when the member
     * has to fill in the sign-up form first.
     */
    @Transactional
    public Optional<User> registerIfComplete(SocialProfile profile) {
        var form = new SocialSignupForm(profile.nickname(), profile.email());
        if (!validator.validate(form).isEmpty() || profileRepository.existsByEmail(form.getEmail())
                || profileRepository.existsByNickname(form.getNickname())) {
            return Optional.empty();
        }
        return Optional.of(register(profile, form));
    }

    /** The sign-up form filled with what the provider shared, leaving out an email or nickname already in use. */
    @Transactional(readOnly = true)
    public SocialSignupForm suggestedForm(SocialProfile profile) {
        var form = new SocialSignupForm(profile.nickname(), profile.email());
        if (form.getEmail() != null && profileRepository.existsByEmail(form.getEmail())) {
            form.setEmail(null);
        }
        if (form.getNickname() != null && profileRepository.existsByNickname(form.getNickname())) {
            form.setNickname(null);
        }
        return form;
    }

    /**
     * Creates an ACTIVE member without a password and with a generated username, joins the sign-up group and links
     * the SNS account. 409 with the field when the email or nickname is taken.
     */
    @Transactional
    public User register(SocialProfile profile, SocialSignupForm form) {
        requireUnlinked(profile);
        var user = accountService.createWithGeneratedUsername(profile.provider(), form.getNickname(), form.getEmail()).user();
        signupGroups.join(user);
        links.save(new UserOAuthAccount(user, profile.provider(), profile.providerUserId(), profile.email()));
        auditRecorder.recordMemberAction(AuditAction.MEMBER_SOCIAL_REGISTER, user, detail(profile.provider()));
        return user;
    }

    /** Links the SNS account to an ACTIVE member (not an administrator, 404). */
    @Transactional
    public void link(Long userId, SocialProfile profile) {
        var user = requireActiveMember(userId);
        requireUnlinked(profile);
        if (links.findByUser_IdAndProvider(userId, profile.provider()).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, PROVIDER_LINKED);
        }
        links.save(new UserOAuthAccount(user, profile.provider(), profile.providerUserId(), profile.email()));
        auditRecorder.recordMemberAction(AuditAction.MEMBER_SOCIAL_LINK, user, detail(profile.provider()));
    }

    /** Unlinks a provider, unless it is the member's only way to sign in (no password, no other link). */
    @Transactional
    public void unlink(Long userId, String provider) {
        var user = requireActiveMember(userId);
        var link = links.findByUser_IdAndProvider(userId, provider)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, NOT_LINKED));
        if (!user.hasPassword() && links.countByUser_Id(userId) <= 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, LAST_SIGN_IN_METHOD);
        }
        links.delete(link);
        auditRecorder.recordMemberAction(AuditAction.MEMBER_SOCIAL_UNLINK, user, detail(provider));
    }

    /** Remembers when the SNS account was last used to sign in. */
    @Transactional
    public void recordSignIn(SocialProfile profile) {
        links.findByProviderAndProviderUserId(profile.provider(), profile.providerUserId())
                .ifPresent(link -> {
                    link.setLastLoginAt(Instant.now());
                    link.setProviderEmail(profile.email());
                });
    }

    private void requireUnlinked(SocialProfile profile) {
        if (links.findByProviderAndProviderUserId(profile.provider(), profile.providerUserId()).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, IDENTITY_TAKEN);
        }
    }

    private User requireActiveMember(Long userId) {
        var user = members.require(userId);
        if (user.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "사용할 수 없는 계정입니다.");
        }
        return user;
    }

    static String detail(String provider) {
        return "provider=" + provider;
    }
}
