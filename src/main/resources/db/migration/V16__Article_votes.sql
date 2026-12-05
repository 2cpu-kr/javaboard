-- Recommending (추천) and not recommending (비추천) posts. Each board switches them on separately and decides whether
-- its list shows the counts; all start off.
ALTER TABLE boards ADD COLUMN use_recommend BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE boards ADD COLUMN use_disrecommend BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE boards ADD COLUMN show_votes_in_list BOOLEAN NOT NULL DEFAULT FALSE;

-- A post's counts, kept with the post so lists need no counting; changed together with article_votes.
ALTER TABLE articles ADD COLUMN recommend_count INT NOT NULL DEFAULT 0;
ALTER TABLE articles ADD COLUMN disrecommend_count INT NOT NULL DEFAULT 0;

-- Who recommended (UP) or did not recommend (DOWN) which post: one vote per member and post, which the member may
-- take back or turn around. The rows go with the post, and with a purged member (the counts are lowered).
-- Times are written by the application in the storage time zone (no database defaults).
CREATE TABLE article_votes (
    article_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    vote_type VARCHAR(10) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_article_votes PRIMARY KEY (article_id, user_id),
    CONSTRAINT fk_article_votes_article FOREIGN KEY (article_id) REFERENCES articles (id),
    CONSTRAINT fk_article_votes_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_article_votes_type CHECK (vote_type IN ('UP', 'DOWN'))
);

-- A member's votes (purging a member).
CREATE INDEX idx_article_votes_user ON article_votes (user_id);
