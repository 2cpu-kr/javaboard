package com.javaboard.service.member.recovery;

import com.javaboard.domain.common.Sha256;
import com.javaboard.domain.member.EmailVerification;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.member.User;
import com.javaboard.repository.member.EmailVerificationRepository;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.service.mail.MailService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Finding a username and asking for a password reset link (bean {@code accountRecovery} for the templates). Both go
 * only to the email of an active member account (administrators recover through another administrator), and the pages
 * answer the same whether or not anything was sent, so nobody learns who is a member. Each send is an
 * {@code email_verifications} row (purpose {@link #FIND_USERNAME} or {@link #PASSWORD_RESET}); an account gets at
 * most one mail of each kind per {@link #RESEND_WAIT}. A reset link holds a random token whose SHA-256 alone is
 * stored; it works once, for {@link #RESET_LINK_LIFETIME}, and only the newest one does.
 */
@Service("accountRecovery")
public class AccountRecoveryService {

    public static final String FIND_USERNAME = "FIND_USERNAME";
    public static final String PASSWORD_RESET = "PASSWORD_RESET";
    public static final Duration RESET_LINK_LIFETIME = Duration.ofHours(1);
    static final Duration RESEND_WAIT = Duration.ofMinutes(1);
    public static final String RESET_PATH = "/reset-password";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String IGNORE = "\n\n직접 요청하지 않았다면 이 메일을 무시하세요.";

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AdminUserRepository adminUserRepository;
    private final EmailVerificationRepository verificationRepository;
    private final MailService mailService;

    public AccountRecoveryService(UserRepository userRepository, UserProfileRepository profileRepository,
                                  AdminUserRepository adminUserRepository,
                                  EmailVerificationRepository verificationRepository, MailService mailService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.adminUserRepository = adminUserRepository;
        this.verificationRepository = verificationRepository;
        this.mailService = mailService;
    }

    /** Whether the recovery pages work (mail is set up). */
    public boolean available() {
        return mailService.available();
    }

    /** Mails the username of the member with this email, if there is one. */
    @Transactional
    public void sendUsername(String email) {
        if (!available() || email == null) {
            return;
        }
        profileRepository.findByEmail(email).map(profile -> profile.getUser()).filter(this::recoverable)
                .filter(user -> record(user, FIND_USERNAME, email, Sha256.hex(newToken()), RESEND_WAIT))
                .ifPresent(user -> mailService.send(email, "아이디 안내",
                        "요청하신 아이디입니다.\n\n아이디: " + user.getUsername() + "\n\n로그인: "
                                + mailService.link("/login") + IGNORE));
    }

    /** Mails a password reset link when the username and the email belong to the same member. */
    @Transactional
    public void sendResetLink(String username, String email) {
        if (!available() || username == null || email == null) {
            return;
        }
        userRepository.findByUsername(username).filter(this::recoverable)
                .filter(user -> profileRepository.findById(user.getId())
                        .map(profile -> email.equals(profile.getEmail())).orElse(false))
                .ifPresent(user -> {
                    var token = newToken();
                    if (record(user, PASSWORD_RESET, email, Sha256.hex(token), RESET_LINK_LIFETIME)) {
                        mailService.send(email, "비밀번호 재설정", "아래 링크에서 새 비밀번호를 정하세요. 링크는 "
                                + RESET_LINK_LIFETIME.toHours() + "시간 동안 한 번만 쓸 수 있습니다.\n\n"
                                + mailService.link(RESET_PATH + "?token=" + token) + IGNORE
                                + " 비밀번호는 바뀌지 않습니다.");
                    }
                });
    }

    /** An account whose recovery mails are sent and links work: an active member, not an administrator. */
    public boolean recoverable(User user) {
        return user.getStatus() == MemberStatus.ACTIVE && adminUserRepository.findByUser_Id(user.getId()).isEmpty();
    }

    /**
     * Records a send unless one of the same kind went out within {@link #RESEND_WAIT}; earlier rows of the kind are
     * spent (an older link stops working) and expired ones dropped.
     */
    private boolean record(User user, String purpose, String email, String tokenHash, Duration lifetime) {
        var now = Instant.now();
        if (verificationRepository.existsByUserAndPurposeAndCreatedAtAfter(user, purpose, now.minus(RESEND_WAIT))) {
            return false;
        }
        verificationRepository.deleteExpired(user, purpose, now);
        verificationRepository.useAll(user, purpose, now);
        verificationRepository.save(new EmailVerification(user, email, purpose, tokenHash, now.plus(lifetime)));
        return true;
    }

    private static String newToken() {
        var bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
