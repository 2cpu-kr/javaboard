-- Writing limits (docs/FEATURES.md "Writing limits") count a member's or a visitor IP's recent posts and comments in
-- board_audit_logs by action within a time window. On PostgreSQL the table is partitioned by month (V26): an index on
-- the parent is made on every partition, and on partitions made later.
CREATE INDEX idx_board_audit_logs_user_action ON board_audit_logs (user_id, action, created_at);
CREATE INDEX idx_board_audit_logs_ip_action ON board_audit_logs (ip_address, action, created_at);
