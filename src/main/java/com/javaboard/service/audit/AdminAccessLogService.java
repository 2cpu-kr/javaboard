package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import com.javaboard.repository.security.AdminUserRepository;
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

    private final AdminAccessLogRepository repository;
    private final AdminUserRepository adminUserRepository;

    public AdminAccessLogService(AdminAccessLogRepository repository, AdminUserRepository adminUserRepository) {
        this.repository = repository;
        this.adminUserRepository = adminUserRepository;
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
