-- App push notifications (docs/FEATURES.md "Member app API"). Each app sign-in (a device) may hold the push token the
-- app got from Firebase Cloud Messaging; it goes with the sign-in (sign-out, expiry, password change). Whether a member
-- wants app push at all is a notification channel like LOGIN_ALERT, so the CHECK constraint grows by APP_PUSH.
ALTER TABLE app_sessions ADD COLUMN push_token VARCHAR(512);
CREATE INDEX idx_app_sessions_push_token ON app_sessions (push_token);

ALTER TABLE notification_channel_settings DROP CONSTRAINT ck_notification_channel_settings_channel;
ALTER TABLE notification_channel_settings ADD CONSTRAINT ck_notification_channel_settings_channel
    CHECK (channel IN ('LOGIN_ALERT', 'APP_PUSH'));
