-- How long a board marks posts and comments as new ("N"), in hours from when they were written; 0 shows no mark.
-- Existing boards keep the former fixed 24 hours.
ALTER TABLE boards ADD COLUMN new_mark_hours INT NOT NULL DEFAULT 24;
ALTER TABLE boards ADD CONSTRAINT ck_boards_new_mark_hours CHECK (new_mark_hours BETWEEN 0 AND 8760);
