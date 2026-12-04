package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.dto.audit.AdminAccessLogView;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.time.format.DateTimeFormatter;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.security.CurrentAdmin;
import org.springframework.http.HttpHeaders;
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
    private final CurrentAdmin currentAdmin;
    private final AdminListSettings listSettings;
    private final EntityManager entityManager;

    public AdminAccessLogService(AdminAccessLogRepository repository, CurrentAdmin currentAdmin,
                                 AdminListSettings listSettings, EntityManager entityManager) {
        this.repository = repository;
        this.currentAdmin = currentAdmin;
        this.listSettings = listSettings;
        this.entityManager = entityManager;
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

    /**
     * Records a successful form sign-in (who, from where) in its own transaction; there is no business change to
     * join. {@code adminUserId} is {@code null} for a member. No credentials or request data are stored.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginSuccess(Long userId, Long adminUserId, String ipAddress, String userAgent) {
        var user = entityManager.getReference(User.class, userId);
        var admin = adminUserId != null ? entityManager.getReference(AdminUser.class, adminUserId) : null;
        repository.save(new AdminAccessLog(user, admin, "LOGIN_SUCCESS", "POST", "/login", null, null, true,
                ipAddress, userAgent, null));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSiteSettingUpdate(String settingKey) {
        recordAdminAction("SITE_SETTING_UPDATE", "PUT", "/api/admin/settings", "SITE_SETTING", settingKey);
    }

    /**
     * Records a successful action by the signed-in administrator in the caller's transaction,
     * so the log and the change commit or roll back together.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAdminAction(String action, String httpMethod, String path, String targetType, String targetId) {
        var admin = currentAdmin.require();
        var request = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
        String ipAddress = request != null ? request.getRemoteAddr() : null;
        String userAgent = request != null ? request.getHeader(HttpHeaders.USER_AGENT) : null;

        repository.save(new AdminAccessLog(admin.getUser(), admin, action, httpMethod, path, targetType, targetId, true,
                ipAddress, userAgent, "username=" + admin.getUser().getUsername()));
    }
}
