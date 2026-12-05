-- Current visitors (the "현재 접속자" count): one row per visitor with the time of their last page request. The key is
-- a hash (a member's id, or a guest's IP and browser), so neither IP addresses nor member ids are stored, and there
-- is no foreign key. Rows older than the counting window are deleted by the application. Used only while
-- javaboard.presence.store is db (the default); with redis the visitors are kept in Redis instead.
CREATE TABLE current_visitors (
    visitor_key VARCHAR(64) NOT NULL,
    last_seen_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_current_visitors PRIMARY KEY (visitor_key)
);

CREATE INDEX idx_current_visitors_last_seen ON current_visitors (last_seen_at);
