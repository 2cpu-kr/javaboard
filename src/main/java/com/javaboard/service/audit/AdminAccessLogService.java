package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import com.javaboard.repository.audit.AdminAccessLogRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AdminAccessLogService {

    private final AdminAccessLogRepository repository;

    public AdminAccessLogService(AdminAccessLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSiteSettingUpdate(String settingKey) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new IllegalStateException("An authenticated actor is required to audit a site setting update");
        }

        var request = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
        String ipAddress = request != null ? request.getRemoteAddr() : null;
        String userAgent = request != null ? request.getHeader(HttpHeaders.USER_AGENT) : null;

        // The current security principal is not linked to a database user or admin ID.
        repository.save(new AdminAccessLog(null, null, "SITE_SETTING_UPDATE", "PUT",
                "/api/admin/settings", "SITE_SETTING", settingKey, true,
                ipAddress, userAgent, "username=" + authentication.getName()));
    }
}
