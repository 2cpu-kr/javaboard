package com.javaboard.service.admin;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.domain.member.MemberStatus;
import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.dto.admin.AdminUserCreateRequest;
import com.javaboard.dto.admin.AdminUserUpdateRequest;
import com.javaboard.dto.admin.AdminUserView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.security.SessionAccountGuard;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AdminAccessLogService;
import com.javaboard.service.member.AccountService;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin account management. Listing is open to every administrator; creating and deleting require an
 * active SUPER_ADMIN. SUPER_ADMIN accounts are protected: they cannot be deleted, and only their owner can
 * edit them (email and password; the username and role never change). Deleting is a soft delete:
 * the user is marked WITHDRAWN and the admin record deactivated, so audit log links stay intact.
 */
@Service
public class AdminUserService {

    private static final String WITHDRAWN = MemberStatus.WITHDRAWN.name();
    private static final String NICKNAME_IS_USED = "아이디가 다른 회원의 닉네임과 같아 사용할 수 없습니다.";

    private final AdminUserRepository adminUserRepository;
    private final UserProfileRepository profileRepository;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final CurrentAdmin currentAdmin;
    private final AdminAccessLogService auditService;
    private final SessionAccountGuard sessionAccountGuard;
    private final DisplayTime displayTime;

    public AdminUserService(AdminUserRepository adminUserRepository, UserProfileRepository profileRepository,
                            AccountService accountService, PasswordEncoder passwordEncoder,
                            CurrentAdmin currentAdmin, AdminAccessLogService auditService,
                            SessionAccountGuard sessionAccountGuard, DisplayTime displayTime) {
        this.adminUserRepository = adminUserRepository;
        this.profileRepository = profileRepository;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
        this.currentAdmin = currentAdmin;
        this.auditService = auditService;
        this.sessionAccountGuard = sessionAccountGuard;
        this.displayTime = displayTime;
    }

    /** Admin accounts that are not deleted, oldest first. */
    @Transactional(readOnly = true)
    public List<AdminUserView> findAll() {
        var admins = adminUserRepository.findAllByUser_StatusNotOrderByIdAsc(WITHDRAWN);
        Map<Long, String> emails = new HashMap<>();
        profileRepository.findAllById(admins.stream().map(admin -> admin.getUser().getId()).toList())
                .forEach(profile -> emails.put(profile.getUserId(), profile.getEmail()));
        return admins.stream().map(admin -> toView(admin, emails.get(admin.getUser().getId()))).toList();
    }

    @Transactional
    public AdminUserView create(AdminUserCreateRequest request) {
        currentAdmin.requireSuperAdmin();
        // The username doubles as the nickname; usernames of deleted (withdrawn) accounts are never reused.
        var user = accountService.create(request.username(), request.password(), request.username(), request.email(),
                NICKNAME_IS_USED).user();
        var admin = adminUserRepository.save(new AdminUser(user, AdminRoles.ADMIN));

        auditService.recordAdminAction(AuditAction.ADMIN_USER_CREATE, String.valueOf(admin.getId()));
        return toView(admin, request.email());
    }

    /** Changes the email, and the password when one is given. The username and role cannot be changed. */
    @Transactional
    public AdminUserView update(Long adminUserId, AdminUserUpdateRequest request) {
        var actor = currentAdmin.requireSuperAdmin();
        var target = findLive(adminUserId);
        if (isProtected(target) && !target.getId().equals(actor.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "보호된 관리자 계정(슈퍼 관리자)은 본인만 수정할 수 있습니다.");
        }

        var user = target.getUser();
        var profile = profileRepository.findById(user.getId()).orElse(null);
        if (profile == null || !request.email().equals(profile.getEmail())) {
            accountService.requireEmailFree(request.email());
            if (profile == null) {
                // Accounts created outside this screen (e.g. the seeded admin) may have no profile yet.
                accountService.createProfile(user, user.getUsername(), request.email(),
                        "아이디가 다른 회원의 닉네임과 같아 이메일을 저장할 수 없습니다.");
            } else {
                profile.setEmail(request.email());
                profile.setEmailVerified(false);
                profile.setEmailVerifiedAt(null);
            }
        }
        if (request.password() != null) {
            var hash = passwordEncoder.encode(request.password());
            user.setPasswordHash(hash);
            // Other sessions of this account end on their next request; the editor's own session stays.
            sessionAccountGuard.refreshCurrentSession(user.getId(), hash);
        }

        auditService.recordAdminAction(AuditAction.ADMIN_USER_UPDATE, String.valueOf(target.getId()));
        return toView(target, request.email());
    }

    @Transactional
    public void delete(Long adminUserId) {
        var actor = currentAdmin.requireSuperAdmin();
        var target = findLive(adminUserId);
        if (isProtected(target)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "보호된 관리자 계정(슈퍼 관리자)은 삭제할 수 없습니다.");
        }
        if (target.getId().equals(actor.getId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "자기 자신의 계정은 삭제할 수 없습니다.");
        }

        var user = target.getUser();
        user.setStatus(WITHDRAWN);
        user.setWithdrawnAt(Instant.now());
        target.setIsActive(false);

        auditService.recordAdminAction(AuditAction.ADMIN_USER_DELETE, String.valueOf(target.getId()));
    }

    private AdminUser findLive(Long adminUserId) {
        return adminUserRepository.findById(adminUserId)
                .filter(admin -> !WITHDRAWN.equals(admin.getUser().getStatus()))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "관리자 계정을 찾을 수 없습니다."));
    }

    static boolean isProtected(AdminUser admin) {
        return AdminRoles.SUPER_ADMIN.equals(admin.getAdminRole());
    }

    private AdminUserView toView(AdminUser admin, String email) {
        var user = admin.getUser();
        boolean active = Boolean.TRUE.equals(admin.getIsActive()) && MemberStatus.ACTIVE.name().equals(user.getStatus());
        return new AdminUserView(admin.getId(), user.getUsername(), email, admin.getAdminRole(), active,
                isProtected(admin), displayTime.format(admin.getCreatedAt()),
                displayTime.format(user.getLastLoginAt()), user.getLastLoginIp());
    }
}
