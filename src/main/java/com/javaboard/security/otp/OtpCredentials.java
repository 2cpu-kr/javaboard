package com.javaboard.security.otp;

import com.javaboard.domain.member.UserRecoveryCode;
import com.javaboard.repository.member.UserRecoveryCodeRepository;
import com.javaboard.repository.member.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * An account's stored OTP: the encrypted secret with the step of the last accepted code, and the recovery codes.
 * Checks what someone typed at the OTP step: a six-digit code from their app (each code once: its step must be later
 * than the last accepted one) or one of their unused recovery codes (used up by this). The user row is locked while
 * checking, so two requests cannot both pass with one code.
 */
@Service
public class OtpCredentials {

    public enum Result { CODE, RECOVERY_CODE, WRONG }

    private static final Logger log = LoggerFactory.getLogger(OtpCredentials.class);

    private final UserRepository users;
    private final UserRecoveryCodeRepository recoveryCodes;
    private final OtpSecretCipher cipher;
    private final TotpCodes totp;

    public OtpCredentials(UserRepository users, UserRecoveryCodeRepository recoveryCodes, OtpSecretCipher cipher,
                     TotpCodes totp) {
        this.users = users;
        this.recoveryCodes = recoveryCodes;
        this.cipher = cipher;
        this.totp = totp;
    }

    /** Whether the account has OTP set up. */
    @Transactional(readOnly = true)
    public boolean enrolled(long userId) {
        return users.findById(userId).map(user -> Boolean.TRUE.equals(user.getTotpEnabled())).orElse(false);
    }

    @Transactional(readOnly = true)
    public long remainingRecoveryCodes(long userId) {
        return recoveryCodes.countByUserIdAndUsedAtIsNull(userId);
    }

    @Transactional
    public Result verify(long userId, String typed) {
        var user = users.findForOtp(userId)
                .filter(found -> Boolean.TRUE.equals(found.getTotpEnabled()) && found.getTotpSecretEnc() != null)
                .orElse(null);
        if (user == null || !cipher.available()) {
            return Result.WRONG;
        }
        if (TotpCodes.looksLikeCode(typed)) {
            String secret;
            try {
                secret = cipher.decrypt(userId, user.getTotpSecretEnc());
            } catch (IllegalStateException e) {
                // Saved under another key (the key was replaced or lost): no code can match until it is reset.
                log.warn("The OTP secret of user id {} does not decrypt with JAVABOARD_OTP_ENCRYPTION_KEY", userId);
                return Result.WRONG;
            }
            var step = totp.matchingStep(secret, typed, Instant.now());
            if (step.isEmpty() || (user.getTotpLastStep() != null && step.getAsLong() <= user.getTotpLastStep())) {
                return Result.WRONG;
            }
            user.useTotpStep(step.getAsLong());
            return Result.CODE;
        }
        return RecoveryCodes.normalize(typed)
                .flatMap(code -> recoveryCodes.findByUserIdAndCodeHashAndUsedAtIsNull(userId, cipher.recoveryHash(userId, code)))
                .map(code -> {
                    code.use();
                    return Result.RECOVERY_CODE;
                })
                .orElse(Result.WRONG);
    }

    /** Saves a checked secret (encrypted) and a new set of recovery codes, replacing any earlier ones; the codes to show. */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<String> save(long userId, String secret, long step) {
        users.findForOtp(userId).orElseThrow().enableTotp(cipher.encrypt(userId, secret), step);
        recoveryCodes.deleteByUser(userId);
        var codes = RecoveryCodes.generate();
        recoveryCodes.saveAll(codes.stream().map(code -> new UserRecoveryCode(userId, cipher.recoveryHash(userId, code))).toList());
        return codes.stream().map(RecoveryCodes::format).toList();
    }

    /** Forgets the account's OTP and recovery codes. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void clear(long userId) {
        users.findForOtp(userId).orElseThrow().disableTotp();
        recoveryCodes.deleteByUser(userId);
    }
}
