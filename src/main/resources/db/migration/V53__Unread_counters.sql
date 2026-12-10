-- Unread counts kept on the account (docs/FEATURES.md "Unread counts"): every site page and the app show a member's
-- unread notifications and messages, so instead of counting them on each page the account keeps both numbers, raised
-- when one arrives and lowered when one is read or removed (one UPDATE of the member's own row). unread_synced_at is
-- when they were last set again from real counts (at sign-in when older than the site setting member.unread_sync_hours,
-- and whenever the member opens a list); NULL means never, so the first page counts once.
ALTER TABLE users ADD COLUMN unread_notifications INT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN unread_messages INT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN unread_synced_at TIMESTAMP;

-- Counting a member's unread messages again (receiver, not removed, read_at NULL), and removing old notifications
-- (site setting notification.retention_days).
CREATE INDEX idx_messages_unread ON messages (receiver_id, receiver_deleted, read_at);
CREATE INDEX idx_notifications_created_at ON notifications (created_at);
