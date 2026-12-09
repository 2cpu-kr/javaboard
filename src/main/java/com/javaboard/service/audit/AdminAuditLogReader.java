package com.javaboard.service.audit;

import com.javaboard.domain.audit.AdminAuditLog;
import com.javaboard.dto.audit.AuditLogView;
import com.javaboard.repository.audit.AdminAuditLogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Administrators' changes ({@code admin_audit_logs}), shown with the endpoint they went through. */
@Service
public class AdminAuditLogReader extends AuditLogReader<AdminAuditLog> {

    public AdminAuditLogReader(AdminAuditLogRepository repository, AuditLogPaging paging) {
        super(repository, paging);
    }

    @Override
    protected List<String> searchedAttributes() {
        return List.of("path");
    }

    @Override
    protected AuditLogView toView(AdminAuditLog log) {
        return view(log, log.getPath());
    }
}
