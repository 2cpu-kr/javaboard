package com.javaboard.service.member;

import com.javaboard.domain.member.User;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Finds members ({@code users} rows without an {@code admin_users} row): for the member admin screens, and the
 * members other members can reach by nickname (messages).
 */
@Component
public class MemberLookup {

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final UserProfileRepository profileRepository;

    public MemberLookup(UserRepository userRepository, AdminUserRepository adminUserRepository,
                        UserProfileRepository profileRepository) {
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
        this.profileRepository = profileRepository;
    }

    /**
     * The ACTIVE members (not administrators) with these exact nicknames, by nickname, in one query. Nicknames that
     * are unknown, withdrawn, blocked or an administrator's are missing from the answer.
     */
    @Transactional(readOnly = true)
    public Map<String, User> activeByNickname(Collection<String> nicknames) {
        if (nicknames.isEmpty()) {
            return Map.of();
        }
        return profileRepository.findActiveMembersByNickname(nicknames).stream()
                .collect(Collectors.toMap(profile -> profile.getNickname(), profile -> profile.getUser()));
    }

    /** The member with this id, in any status; 404 when there is none or the account is an administrator. */
    public User require(Long memberId) {
        return userRepository.findById(memberId)
                .filter(candidate -> adminUserRepository.findByUser_Id(candidate.getId()).isEmpty())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }
}
