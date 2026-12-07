-- PostgreSQL only (H2 skips it); V34 is the search field check. Search (board search and site search, SiteSearchService) looks for every word with
-- lower(column) LIKE '%word%' in post titles, contents and comments; pg_trgm GIN indexes on those expressions let
-- PostgreSQL find them without reading every row. pg_trgm ships with PostgreSQL and is a trusted extension (13+),
-- so the database owner may create it. Indexes on the partitioned parents apply to every board partition, also the
-- ones created later (BoardPartitions). The operator class is named through the schema the extension is in.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

DO $$
DECLARE
    ops text := (SELECT quote_ident(n.nspname) || '.gin_trgm_ops'
                 FROM pg_extension e JOIN pg_namespace n ON n.oid = e.extnamespace WHERE e.extname = 'pg_trgm');
BEGIN
    EXECUTE 'CREATE INDEX idx_articles_title_trgm ON articles USING gin (lower(title) ' || ops || ')';
    EXECUTE 'CREATE INDEX idx_articles_content_trgm ON articles USING gin (lower(content) ' || ops || ')';
    EXECUTE 'CREATE INDEX idx_article_comments_content_trgm ON article_comments USING gin (lower(content) ' || ops || ')';
END;
$$;
