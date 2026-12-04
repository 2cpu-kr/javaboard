-- SNS(OAuth2) sign-up: accounts created through Naver, Kakao, Google or Apple have no password until the member
-- sets one (NULL: no username/password sign-in), and get a generated username they may change once
-- (username_generated stays TRUE until then). Links live in user_oauth_accounts (V1).
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

ALTER TABLE users ADD COLUMN username_generated BOOLEAN NOT NULL DEFAULT FALSE;
