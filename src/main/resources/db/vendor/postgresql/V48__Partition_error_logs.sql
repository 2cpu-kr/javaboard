-- PostgreSQL only (H2 skips it). error_logs (RANGE on created_at) and not_found_logs (RANGE on month_start) become
-- partitioned by month like the audit logs (V26, V30): partitions <table>_pYYYYMM from the oldest row's month, or
-- last month, to 12 months ahead; the application keeps 12 months ahead from then on
-- (service/partition/MonthlyPartitions) and administrators drop past months in "DB 파티션". Primary keys gain the
-- partition key: (id, created_at), (id, month_start); the unique (ip_address, month_start) already holds it. Rows
-- and ids are kept.
CREATE FUNCTION pg_temp.partition_by_month(tbl text, part_key text) RETURNS void
LANGUAGE plpgsql AS $$
DECLARE
    m date;
    last_month date := (date_trunc('month', LOCALTIMESTAMP) + interval '12 months')::date;
    next_id bigint;
BEGIN
    EXECUTE format('CREATE TABLE %I (LIKE %I INCLUDING DEFAULTS INCLUDING IDENTITY) PARTITION BY RANGE (%I)',
                   tbl || '_new', tbl, part_key);
    EXECUTE format('SELECT date_trunc(''month'', least(coalesce(min(%I), LOCALTIMESTAMP), '
                   'LOCALTIMESTAMP - interval ''1 month''))::date FROM %I', part_key, tbl) INTO m;
    WHILE m <= last_month LOOP
        EXECUTE format('CREATE TABLE %I PARTITION OF %I FOR VALUES FROM (%L) TO (%L)',
                       tbl || '_p' || to_char(m, 'YYYYMM'), tbl || '_new', m, (m + interval '1 month')::date);
        m := (m + interval '1 month')::date;
    END LOOP;
    EXECUTE format('INSERT INTO %I SELECT * FROM %I', tbl || '_new', tbl);
    EXECUTE format('SELECT coalesce(max(id), 0) + 1 FROM %I', tbl) INTO next_id;
    EXECUTE format('DROP TABLE %I', tbl);
    EXECUTE format('ALTER TABLE %I RENAME TO %I', tbl || '_new', tbl);
    EXECUTE format('ALTER SEQUENCE %s RENAME TO %I', pg_get_serial_sequence(tbl, 'id'), tbl || '_id_seq');
    PERFORM setval(pg_get_serial_sequence(tbl, 'id'), next_id, false);
    EXECUTE format('ALTER TABLE %I ADD CONSTRAINT %I PRIMARY KEY (id, %I)', tbl, tbl || '_pkey', part_key);
END;
$$;

SELECT pg_temp.partition_by_month('error_logs', 'created_at');
ALTER TABLE error_logs ADD CONSTRAINT fk_error_logs_user FOREIGN KEY (user_id) REFERENCES users (id);
CREATE INDEX idx_error_logs_created ON error_logs (created_at);
CREATE INDEX idx_error_logs_user ON error_logs (user_id);

SELECT pg_temp.partition_by_month('not_found_logs', 'month_start');
ALTER TABLE not_found_logs ADD CONSTRAINT uq_not_found_logs_ip_month UNIQUE (ip_address, month_start);
CREATE INDEX idx_not_found_logs_month_count ON not_found_logs (month_start, hit_count);

DROP FUNCTION pg_temp.partition_by_month(text, text);
