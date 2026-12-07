-- Rows that belong to a post carry the post's board, so that on PostgreSQL the post tables can be partitioned by
-- board (db/vendor/postgresql V26) and still be referenced: a partitioned table's keys must include its partition key,
-- so references name the post (or comment) together with its board. The board is copied from the post here and set
-- by the application from then on; a post never changes board.

ALTER TABLE articles ADD CONSTRAINT uk_articles_board UNIQUE (id, board_id);

ALTER TABLE article_comments ADD COLUMN board_id BIGINT;
UPDATE article_comments SET board_id = (SELECT a.board_id FROM articles a WHERE a.id = article_comments.article_id);
ALTER TABLE article_comments ALTER COLUMN board_id SET NOT NULL;
ALTER TABLE article_comments ADD CONSTRAINT uk_article_comments_board UNIQUE (id, board_id);
ALTER TABLE article_comments DROP CONSTRAINT fk_article_comments_article;
ALTER TABLE article_comments DROP CONSTRAINT fk_article_comments_parent;
ALTER TABLE article_comments ADD CONSTRAINT fk_article_comments_article
    FOREIGN KEY (article_id, board_id) REFERENCES articles (id, board_id);
ALTER TABLE article_comments ADD CONSTRAINT fk_article_comments_parent
    FOREIGN KEY (parent_id, board_id) REFERENCES article_comments (id, board_id);

ALTER TABLE article_votes ADD COLUMN board_id BIGINT;
UPDATE article_votes SET board_id = (SELECT a.board_id FROM articles a WHERE a.id = article_votes.article_id);
ALTER TABLE article_votes ALTER COLUMN board_id SET NOT NULL;
ALTER TABLE article_votes DROP CONSTRAINT fk_article_votes_article;
ALTER TABLE article_votes ADD CONSTRAINT fk_article_votes_article
    FOREIGN KEY (article_id, board_id) REFERENCES articles (id, board_id);

ALTER TABLE article_attachments ADD COLUMN board_id BIGINT;
UPDATE article_attachments
SET board_id = (SELECT a.board_id FROM articles a WHERE a.id = article_attachments.article_id);
ALTER TABLE article_attachments ALTER COLUMN board_id SET NOT NULL;
ALTER TABLE article_attachments DROP CONSTRAINT fk_article_attachments_article;
ALTER TABLE article_attachments ADD CONSTRAINT fk_article_attachments_article
    FOREIGN KEY (article_id, board_id) REFERENCES articles (id, board_id);

ALTER TABLE polls ADD COLUMN board_id BIGINT;
UPDATE polls SET board_id = (SELECT a.board_id FROM articles a WHERE a.id = polls.article_id);
ALTER TABLE polls ALTER COLUMN board_id SET NOT NULL;
ALTER TABLE polls DROP CONSTRAINT fk_polls_article;
ALTER TABLE polls ADD CONSTRAINT fk_polls_article FOREIGN KEY (article_id, board_id) REFERENCES articles (id, board_id);

-- Editor images already carry the board they were uploaded to, which is the board of the post they are tied to.
ALTER TABLE editor_images DROP CONSTRAINT fk_editor_images_article;
ALTER TABLE editor_images ADD CONSTRAINT fk_editor_images_article
    FOREIGN KEY (article_id, board_id) REFERENCES articles (id, board_id);
