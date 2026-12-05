package com.javaboard.repository.audit;

import com.javaboard.domain.audit.SecurityAuditLog;

import java.time.Instant;

public interface SecurityAuditLogRepository extends AuditLogRepository<SecurityAuditLog> {

    long countBySuccessAndCreatedAtGreaterThanEqual(Boolean success, Instant since);
}
