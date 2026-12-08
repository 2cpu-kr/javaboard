-- Who sees a board's posts in its list (1:1 문의 boards): ALL lists every post, OWN lists only the viewer's own posts
-- (administrators and the board's managers still see them all). Notices are listed for everyone either way.
ALTER TABLE boards ADD COLUMN list_scope VARCHAR(10) NOT NULL DEFAULT 'ALL';
ALTER TABLE boards ADD CONSTRAINT ck_boards_list_scope CHECK (list_scope IN ('ALL', 'OWN'));
