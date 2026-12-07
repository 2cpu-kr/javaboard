-- Points (docs/FEATURES.md "Points"). Each positive entry keeps how much of it is left to spend or expire
-- (remaining_points; spending takes from the entries that expire first), and the board it came from (NULL for points
-- outside boards). On PostgreSQL point_histories is partitioned by month next (db/vendor/postgresql V30), so the
-- "only once" grants and charges (reading a post, the daily sign-in) are kept unique in point_once instead.
ALTER TABLE point_histories ADD COLUMN remaining_points BIGINT NOT NULL DEFAULT 0;
ALTER TABLE point_histories ADD COLUMN board_id BIGINT;
CREATE INDEX idx_point_histories_board ON point_histories (board_id, created_at);
CREATE INDEX idx_point_histories_created ON point_histories (created_at);

CREATE TABLE point_once (
    user_id BIGINT NOT NULL,
    ref_type VARCHAR(40) NOT NULL,
    ref_id VARCHAR(100) NOT NULL,
    ref_action VARCHAR(60) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_point_once PRIMARY KEY (user_id, ref_type, ref_id, ref_action),
    CONSTRAINT fk_point_once_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

-- Per board: whether it uses points and the points of each action (negative = taken). No row = not used.
CREATE TABLE board_point_settings (
    board_id BIGINT PRIMARY KEY,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    write_points INT NOT NULL DEFAULT 0,
    read_points INT NOT NULL DEFAULT 0,
    comment_points INT NOT NULL DEFAULT 0,
    article_delete_points INT NOT NULL DEFAULT 0,
    comment_delete_points INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_board_point_settings_board FOREIGN KEY (board_id) REFERENCES boards (id)
);

-- Members are told when an administrator gives them points.
ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;
ALTER TABLE notifications ADD CONSTRAINT ck_notifications_type
    CHECK (notification_type IN ('MESSAGE', 'COMMENT', 'COMMENT_REPLY', 'ARTICLE_REPLY', 'POINT'));
