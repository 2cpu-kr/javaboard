package com.javaboard.repository.audit;

import com.javaboard.domain.audit.AdminAccessLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAccessLogRepository extends JpaRepository<AdminAccessLog, Long> {
}
