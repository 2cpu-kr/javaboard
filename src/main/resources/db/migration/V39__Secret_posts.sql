-- Secret posts and comments (docs/FEATURES.md "Secret posts"): a board lets authors choose (OPTIONAL), makes every
-- new post secret (ALWAYS) or neither (OFF). A secret post or comment is seen only by its own author, administrators
-- and the board's managers; it never spreads to replies. On PostgreSQL the columns go on the partitioned parents.
ALTER TABLE boards ADD COLUMN secret_mode VARCHAR(10) NOT NULL DEFAULT 'OFF';
ALTER TABLE boards ADD CONSTRAINT ck_boards_secret_mode CHECK (secret_mode IN ('OFF', 'OPTIONAL', 'ALWAYS'));
ALTER TABLE articles ADD COLUMN is_secret BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE article_comments ADD COLUMN is_secret BOOLEAN NOT NULL DEFAULT FALSE;
