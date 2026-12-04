-- When a member agreed to the terms of service and the privacy policy at sign-up (both are required to sign up, by
-- username or through SNS). NULL for accounts created before this version, and for administrators added directly.
ALTER TABLE users ADD COLUMN terms_agreed_at TIMESTAMP NULL;

ALTER TABLE users ADD COLUMN privacy_agreed_at TIMESTAMP NULL;
