package com.javaboard.service.member;

import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.member.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creating sign-in accounts ({@code users} with their {@code user_profiles} row) and the uniqueness rules they share,
 * for members and administrators alike. Usernames are never reused, including those of withdrawn accounts; emails
 * and nicknames are unique across all profiles. Runs inside the caller's transaction.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class AccountService {

    public static final String USERNAME_TAKEN = "이미 사용 중인 아이디입니다.";
    public static final String EMAIL_TAKEN = "이미 사용 중인 이메일입니다.";
    public static final String NICKNAME_TAKEN = "이미 사용 중인 닉네임입니다.";

    /** A new account and its profile. */
    public record NewAccount(User user, UserProfile profile) {
    }

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    public AccountService(UserRepository userRepository, UserProfileRepository profileRepository,
                          PasswordEncoder passwordEncoder, EntityManager entityManager) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
    }

    /**
     * Creates the account after checking that the username, email and nickname are free (409 otherwise).
     * {@code nicknameTaken} is the message for a taken nickname, since administrators use their username as it.
     */
    public NewAccount create(String username, String rawPassword, String nickname, String email, String nicknameTaken) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, USERNAME_TAKEN);
        }
        requireEmailFree(email);
        requireNicknameFree(nickname, nicknameTaken);
        var user = userRepository.save(new User(username, passwordEncoder.encode(rawPassword)));
        return new NewAccount(user, addProfile(user, nickname, email));
    }

    /** Gives an account without a profile (e.g. the seeded admin) one; the nickname must be free. */
    public UserProfile createProfile(User user, String nickname, String email, String nicknameTaken) {
        requireNicknameFree(nickname, nicknameTaken);
        return addProfile(user, nickname, email);
    }

    public void requireEmailFree(String email) {
        if (profileRepository.existsByEmail(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, EMAIL_TAKEN);
        }
    }

    private void requireNicknameFree(String nickname, String message) {
        if (profileRepository.existsByNickname(nickname)) {
            throw new BusinessException(HttpStatus.CONFLICT, message);
        }
    }

    private UserProfile addProfile(User user, String nickname, String email) {
        var profile = new UserProfile(user, nickname);
        profile.setEmail(email);
        // The profile shares the user's id, so persist it explicitly instead of merging.
        entityManager.persist(profile);
        return profile;
    }
}
