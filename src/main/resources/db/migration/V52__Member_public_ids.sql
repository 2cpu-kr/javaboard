-- A member's public id: a random value (22 URL-safe characters, 128 bits) that site pages and the app API show instead
-- of the username or the numeric id, so neither can be learned from a page and other members cannot be walked through
-- by changing a number. The application fills it (a new account when it is saved, existing accounts at start-up), so
-- the column starts empty; several NULLs never break the unique constraint.
ALTER TABLE users ADD COLUMN public_id VARCHAR(22);
ALTER TABLE users ADD CONSTRAINT uk_users_public_id UNIQUE (public_id);
