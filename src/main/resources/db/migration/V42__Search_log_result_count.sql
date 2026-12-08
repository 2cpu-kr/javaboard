-- V42: how many results each search found, for the "결과가 없는 검색어" statistics. Searches recorded before keep
-- NULL (unknown). On PostgreSQL search_logs is partitioned by month (V26); the column and check reach every partition.
ALTER TABLE search_logs ADD COLUMN result_count INTEGER;
ALTER TABLE search_logs ADD CONSTRAINT ck_search_logs_result_count CHECK (result_count IS NULL OR result_count >= 0);
