package com.javaboard.domain.audit;

/**
 * Which audit table an {@link AuditAction} is written to. The logs are kept apart because they serve different
 * people: what administrators changed ({@code admin_audit_logs}), what members did to their own accounts
 * ({@code member_audit_logs}), what members wrote on boards ({@code board_audit_logs}), and sign-ins and refused
 * requests ({@code security_audit_logs}).
 */
public enum AuditLogKind {
    ADMIN, MEMBER, BOARD, SECURITY
}
