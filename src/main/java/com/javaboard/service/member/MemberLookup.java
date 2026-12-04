package com.javaboard.service.member;

import com.javaboard.domain.member.User;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Finds members for the member admin screens: {@code users} rows without an {@code admin_users} row. */
@Component
public class MemberLookup {

    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;

    public MemberLookup(UserRepository userRepository, AdminUserRepository adminUserRepository) {
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
    }

    /** The member with this id, in any status; 404 when there is none or the account is an administrator. */
    public User require(Long memberId) {
        return userRepository.findById(memberId)
                .filter(candidate -> adminUserRepository.findByUser_Id(candidate.getId()).isEmpty())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."));
    }
}
