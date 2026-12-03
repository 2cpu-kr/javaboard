package com.javaboard.service.admin;

import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.dto.admin.AdminUserCreateRequest;
import com.javaboard.dto.admin.AdminUserUpdateRequest;
import com.javaboard.dto.admin.AdminUserView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.security.CredentialSessionGuard;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AdminAccessLogService;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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

    static final String WITHDRAWN = "WITHDRAWN";
    private static final DateTimeFormatter CREATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final AdminUserRepository adminUserRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentAdmin currentAdmin;
    private final AdminAccessLogService auditService;
    private final EntityManager entityManager;
    private final CredentialSessionGuard credentialGuard;

    public AdminUserService(AdminUserRepository adminUserRepository, UserRepository userRepository,
                            UserProfileRepository profileRepository, PasswordEncoder passwordEncoder,
                            CurrentAdmin currentAdmin, AdminAccessLogService auditService, EntityManager entityManager,
                            CredentialSessionGuard credentialGuard) {
        this.adminUserRepository = adminUserRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentAdmin = currentAdmin;
        this.auditService = auditService;
        this.entityManager = entityManager;
        this.credentialGuard = credentialGuard;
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
        if (userRepository.findByUsername(request.username()).isPresent()) {
            // Includes deleted (withdrawn) accounts: usernames are never reused.
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
        }
        if (profileRepository.existsByEmail(request.email())) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다.");
        }
        if (profileRepository.existsByNickname(request.username())) {
            throw new BusinessException(HttpStatus.CONFLICT, "아이디가 다른 회원의 닉네임과 같아 사용할 수 없습니다.");
        }

        var user = userRepository.save(new User(request.username(), passwordEncoder.encode(request.password())));
        var profile = new UserProfile(user, request.username());
        profile.setEmail(request.email());
        // The profile shares the user's id, so persist it explicitly instead of merging.
        entityManager.persist(profile);
        var admin = adminUserRepository.save(new AdminUser(user, CurrentAdmin.ADMIN));

        auditService.recordAdminAction("ADMIN_USER_CREATE", "POST", "/api/admin/users", "ADMIN_USER",
                String.valueOf(admin.getId()));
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
            if (profileRepository.existsByEmail(request.email())) {
                throw new BusinessException(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다.");
            }
            if (profile == null) {
                // Accounts created outside this screen (e.g. the seeded admin) may have no profile yet.
                if (profileRepository.existsByNickname(user.getUsername())) {
                    throw new BusinessException(HttpStatus.CONFLICT, "아이디가 다른 회원의 닉네임과 같아 이메일을 저장할 수 없습니다.");
                }
                profile = new UserProfile(user, user.getUsername());
                profile.setEmail(request.email());
                entityManager.persist(profile);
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
            credentialGuard.refreshCurrentSession(user.getId(), hash);
        }

        auditService.recordAdminAction("ADMIN_USER_UPDATE", "PUT", "/api/admin/users/{id}", "ADMIN_USER",
                String.valueOf(target.getId()));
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

        auditService.recordAdminAction("ADMIN_USER_DELETE", "DELETE", "/api/admin/users/{id}", "ADMIN_USER",
                String.valueOf(target.getId()));
    }

    private AdminUser findLive(Long adminUserId) {
        return adminUserRepository.findById(adminUserId)
                .filter(admin -> !WITHDRAWN.equals(admin.getUser().getStatus()))
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "관리자 계정을 찾을 수 없습니다."));
    }

    static boolean isProtected(AdminUser admin) {
        return CurrentAdmin.SUPER_ADMIN.equals(admin.getAdminRole());
    }

    private static AdminUserView toView(AdminUser admin, String email) {
        var user = admin.getUser();
        boolean active = Boolean.TRUE.equals(admin.getIsActive()) && "ACTIVE".equals(user.getStatus());
        return new AdminUserView(admin.getId(), user.getUsername(), email, admin.getAdminRole(), active,
                isProtected(admin), admin.getCreatedAt() != null ? CREATED_AT_FORMAT.format(admin.getCreatedAt()) : null,
                user.getLastLoginAt() != null ? CREATED_AT_FORMAT.format(user.getLastLoginAt()) : null, user.getLastLoginIp());
    }
}
