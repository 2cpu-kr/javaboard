-- Sign-in failures per account are counted within a time window set by administrators
-- (site setting login.failure_window_minutes): login_failed_since is when the current window's first failure
-- happened (NULL = no failures counted). failed_login_count counts the failures since then; once it reaches
-- login.max_failures_per_account the account is locked until locked_until and both start again.
ALTER TABLE users ADD COLUMN login_failed_since TIMESTAMP;
