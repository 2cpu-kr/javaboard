-- A board's write template and post notice (docs/FEATURES.md "Write templates and post notices"), set by
-- administrators per board. write_template is put into the text box of a new post while write_template_enabled is on
-- (the writer fills it in; the post keeps what they send). post_notice is shown, never stored in posts, above the
-- post's text (TOP), under it (BOTTOM), both (BOTH) or not at all (NONE). Plain text, NULL when empty.
ALTER TABLE boards ADD COLUMN write_template TEXT;
ALTER TABLE boards ADD COLUMN write_template_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE boards ADD COLUMN post_notice TEXT;
ALTER TABLE boards ADD COLUMN post_notice_position VARCHAR(10) NOT NULL DEFAULT 'NONE';
ALTER TABLE boards ADD CONSTRAINT ck_boards_post_notice_position
    CHECK (post_notice_position IN ('NONE', 'TOP', 'BOTTOM', 'BOTH'));
