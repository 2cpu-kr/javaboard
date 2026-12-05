package com.javaboard.service.audit;

import com.javaboard.domain.audit.BoardAuditLog;
import com.javaboard.dto.audit.AuditLogView;
import com.javaboard.repository.audit.BoardAuditLogRepository;
import org.springframework.stereotype.Service;

/** Members' writing on boards ({@code board_audit_logs}), shown with the post or comment, e.g. {@code ARTICLE #12}. */
@Service
public class BoardAuditLogReader extends AuditLogReader<BoardAuditLog> {

    public BoardAuditLogReader(BoardAuditLogRepository repository, AuditLogPaging paging) {
        super(repository, paging);
    }

    @Override
    protected AuditLogView toView(BoardAuditLog log) {
        return view(log, log.getTargetType() + " #" + log.getTargetId());
    }
}
