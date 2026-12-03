package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.dto.audit.AdminAccessLogView;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.time.format.DateTimeFormatter;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.security.DatabaseUserPrincipal;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AdminAccessLogService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    private static final DateTimeFormatter CREATED_AT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final AdminAccessLogRepository repository;
    private final AdminUserRepository adminUserRepository;
    private final AdminListSettings listSettings;

    public AdminAccessLogService(AdminAccessLogRepository repository, AdminUserRepository adminUserRepository,
                                 AdminListSettings listSettings) {
        this.repository = repository;
        this.adminUserRepository = adminUserRepository;
        this.listSettings = listSettings;
    }

    /**
     * Returns one page (1-based) of audit logs, newest first. Page numbers below 1 are treated as 1.
     * The page size comes from the {@code admin.page_size} site setting.
     */
    @Transactional(readOnly = true)
    public Page<AdminAccessLogView> findPage(int page) {
        var pageable = PageRequest.of(Math.max(page, 1) - 1, listSettings.pageSize(), NEWEST_FIRST);
        return repository.findAllBy(pageable).map(AdminAccessLogService::toView);
    }

    /** The {@code limit} most recent audit logs, newest first. */
    @Transactional(readOnly = true)
    public List<AdminAccessLogView> findRecent(int limit) {
        return repository.findAllBy(PageRequest.of(0, limit, NEWEST_FIRST)).map(AdminAccessLogService::toView).getContent();
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return repository.count();
    }

    /** Number of logs created at or after {@code since} with the given outcome. */
    @Transactional(readOnly = true)
    public long countSince(Instant since, boolean success) {
        return repository.countBySuccessAndCreatedAtGreaterThanEqual(success, since);
    }

    private static AdminAccessLogView toView(AdminAccessLog log) {
        boolean success = Boolean.TRUE.equals(log.getSuccess());
        return new AdminAccessLogView(log.getId(),
                log.getUser() != null ? log.getUser().getUsername() : null,
                log.getAction(), log.getPath(), log.getIpAddress(), success,
                success ? null : log.getDetail(),
                log.getCreatedAt() != null ? CREATED_AT_FORMAT.format(log.getCreatedAt()) : null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSecurityFailure(String action, String path, String reason, String ipAddress, String userAgent) {
        repository.save(new AdminAccessLog(null, null, action, null,
                path, null, null, false, ipAddress, userAgent, reason));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSiteSettingUpdate(String settingKey) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof DatabaseUserPrincipal principal)
                || principal.getAdminUserId() == null) {
            throw new AccessDeniedException("An authenticated database administrator is required");
        }
        var admin = adminUserRepository.findByIdAndUser_Id(principal.getAdminUserId(), principal.getUserId())
                .filter(candidate -> Boolean.TRUE.equals(candidate.getIsActive()))
                .filter(candidate -> "ACTIVE".equals(candidate.getUser().getStatus()))
                .filter(candidate -> "ADMIN".equals(candidate.getAdminRole()) || "SUPER_ADMIN".equals(candidate.getAdminRole()))
                .orElseThrow(() -> new AccessDeniedException("The administrator no longer has access"));

        var request = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
        String ipAddress = request != null ? request.getRemoteAddr() : null;
        String userAgent = request != null ? request.getHeader(HttpHeaders.USER_AGENT) : null;

        repository.save(new AdminAccessLog(admin.getUser(), admin, "SITE_SETTING_UPDATE", "PUT",
                "/api/admin/settings", "SITE_SETTING", settingKey, true,
                ipAddress, userAgent, "username=" + authentication.getName()));
    }
}
