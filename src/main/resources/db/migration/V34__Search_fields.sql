-- Search: board searches may also look in comments ('ALL' = title, content and comments, the new default;
-- 'COMMENT' = comments only), and site searches (/search) are recorded too as field 'SITE' with board_id 0 (no board
-- has id 0; search_logs.board_id has no foreign key).
ALTER TABLE search_logs DROP CONSTRAINT ck_search_logs_field;
ALTER TABLE search_logs ADD CONSTRAINT ck_search_logs_field
    CHECK (search_field IN ('ALL', 'TITLE_CONTENT', 'TITLE', 'CONTENT', 'COMMENT', 'AUTHOR', 'SITE'));
