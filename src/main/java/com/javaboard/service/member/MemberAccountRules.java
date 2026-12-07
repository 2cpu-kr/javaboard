package com.javaboard.service.member;

import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.service.wordfilter.WordFilter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The rules a member account follows whoever writes it, the member (sign-up, own page) or an administrator (member
 * management): username, email and nickname free (409), and a new nickname free of the nickname banned words. Field
 * formats are the same annotations on every form ({@code @UsernameField}, {@code @NicknameField}, {@code @EmailField}).
 * Runs inside the caller's transaction.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class MemberAccountRules {

    private final AccountService accountService;
    private final UserProfileRepository profileRepository;
    private final WordFilter wordFilter;

    public MemberAccountRules(AccountService accountService, UserProfileRepository profileRepository, WordFilter wordFilter) {
        this.accountService = accountService;
        this.profileRepository = profileRepository;
        this.wordFilter = wordFilter;
    }

    public AccountService.NewAccount create(String username, String rawPassword, String nickname, String email) {
        wordFilter.requireAllowedNickname(nickname);
        return accountService.create(username, rawPassword, nickname, email, AccountService.NICKNAME_TAKEN);
    }

    /**
     * Saves the nickname, the email and, when given, a new password; returns the names of what changed (nickname,
     * email, password), empty when nothing did. Only a new nickname is checked against the banned words, so a member
     * whose old one became banned can still change other things.
     */
    public Set<String> change(User user, UserProfile profile, String nickname, String email, String newPassword) {
        var changed = new LinkedHashSet<String>();
        if (!nickname.equals(profile.getNickname())) {
            wordFilter.requireAllowedNickname(nickname);
        }
        if (accountService.changeNickname(profile, nickname)) {
            changed.add("nickname");
        }
        if (accountService.changeEmail(profile, email)) {
            changed.add("email");
        }
        if (newPassword != null) {
            accountService.changePassword(user, newPassword);
            changed.add("password");
        }
        return changed;
    }

    /** The member's profile (nickname, email); 404 when the account has none. */
    public UserProfile profile(User user) {
        return profileRepository.findById(user.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원 정보를 찾을 수 없습니다."));
    }
}
