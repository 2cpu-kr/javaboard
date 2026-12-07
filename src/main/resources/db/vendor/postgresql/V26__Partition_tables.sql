-- PostgreSQL only (Flyway location db/vendor/{vendor}; H2 skips it). Database creation rule (docs/DB_DESIGN.md):
--   * The post tables are partitioned by board (LIST on board_id): articles, article_comments, article_votes,
--     article_attachments. Each board has one partition per table named <table>_b<board id>, made when the board is
--     made and dropped when it is deleted (service/partition/BoardPartitions); <table>_default takes a row of a board
--     whose partition is missing.
--   * The logs written once and read later are partitioned by month (RANGE on created_at, visit_logs on visit_date):
--     the four audit tables, visit_logs, search_logs, attachment_downloads. Each month is <table>_pYYYYMM; the
--     application keeps the current month and the next 12 made (service/partition/MonthlyPartitions).
-- Keys of a partitioned table include its partition key, so primary keys become (id, board_id) or (id, created_at)
-- and references to posts and comments name their board (V25). Existing rows are moved; ids keep counting.

-- (Constraints PostgreSQL derives for partitions, conparentid <> 0, follow their parent and are skipped.)
-- Rebuilds table tbl as a table partitioned by method (LIST or RANGE) on part_key, with its partitions, rows,
-- identity, keys, indexes and foreign keys (in both directions). Keys gain the partition key when they lack it.
CREATE FUNCTION pg_temp.partition_table(tbl text, part_key text, method text) RETURNS void
LANGUAGE plpgsql AS $$
DECLARE
    rel regclass := tbl::regclass;
    rebuild text[] := '{}';
    restore text[] := '{}';
    seen text[] := '{}';
    cols text;
    statement text;
    r record;
    first_month date;
    m date;
    last_month date := (date_trunc('month', LOCALTIMESTAMP) + interval '12 months')::date;
BEGIN
    -- Primary key first, so a unique key on the same columns as the widened primary key is dropped.
    FOR r IN SELECT conname, pg_get_constraintdef(oid) AS def FROM pg_constraint
             WHERE conrelid = rel AND conparentid = 0 AND contype IN ('p', 'u') ORDER BY contype, conname LOOP
        statement := r.def;
        IF statement !~ ('[(, ]' || part_key || '[,)]') THEN
            statement := regexp_replace(statement, '\)$', ', ' || part_key || ')');
        END IF;
        cols := substring(statement FROM '\(.*\)');
        IF NOT cols = ANY (seen) THEN
            seen := seen || cols;
            rebuild := rebuild || format('ALTER TABLE %I ADD CONSTRAINT %I %s', tbl, r.conname, statement);
        END IF;
    END LOOP;
    FOR r IN SELECT pg_get_indexdef(i.indexrelid) AS def FROM pg_index i
             WHERE i.indrelid = rel AND NOT EXISTS (SELECT 1 FROM pg_constraint c
                                                    WHERE c.conindid = i.indexrelid AND c.conrelid = rel) LOOP
        rebuild := rebuild || r.def;
    END LOOP;
    FOR r IN SELECT conname, pg_get_constraintdef(oid) AS def FROM pg_constraint
             WHERE conrelid = rel AND conparentid = 0 AND contype = 'f' ORDER BY conname LOOP
        rebuild := rebuild || format('ALTER TABLE %I ADD CONSTRAINT %I %s', tbl, r.conname, r.def);
    END LOOP;
    FOR r IN SELECT conrelid::regclass AS source, conname, pg_get_constraintdef(oid) AS def FROM pg_constraint
             WHERE confrelid = rel AND conrelid <> rel AND conparentid = 0 AND contype = 'f' ORDER BY conname LOOP
        EXECUTE format('ALTER TABLE %s DROP CONSTRAINT %I', r.source, r.conname);
        restore := restore || format('ALTER TABLE %s ADD CONSTRAINT %I %s', r.source, r.conname, r.def);
    END LOOP;

    EXECUTE format('CREATE TABLE %I (LIKE %I INCLUDING DEFAULTS INCLUDING CONSTRAINTS INCLUDING IDENTITY) '
                   'PARTITION BY %s (%I)', tbl || '_new', tbl, method, part_key);
    IF method = 'LIST' THEN
        FOR r IN SELECT id FROM boards ORDER BY id LOOP
            EXECUTE format('CREATE TABLE %I PARTITION OF %I FOR VALUES IN (%s)', tbl || '_b' || r.id, tbl || '_new', r.id);
        END LOOP;
        EXECUTE format('CREATE TABLE %I PARTITION OF %I DEFAULT', tbl || '_default', tbl || '_new');
    ELSE
        -- From the oldest row's month (the month before this one when there are none) to 12 months ahead; the
        -- application fills the months ahead in the storage time zone from then on.
        EXECUTE format('SELECT min(%I) FROM %I', part_key, tbl) INTO first_month;
        m := date_trunc('month', least(coalesce(first_month, LOCALTIMESTAMP::date),
                                           (LOCALTIMESTAMP - interval '1 month')::date))::date;
        WHILE m <= last_month LOOP
            EXECUTE format('CREATE TABLE %I PARTITION OF %I FOR VALUES FROM (%L) TO (%L)',
                           tbl || '_p' || to_char(m, 'YYYYMM'), tbl || '_new', m,
                           (m + interval '1 month')::date);
            m := (m + interval '1 month')::date;
        END LOOP;
    END IF;

    EXECUTE format('INSERT INTO %I SELECT * FROM %I', tbl || '_new', tbl);
    EXECUTE format('DROP TABLE %I', tbl);
    EXECUTE format('ALTER TABLE %I RENAME TO %I', tbl || '_new', tbl);
    FOR r IN SELECT attname FROM pg_attribute WHERE attrelid = tbl::regclass AND attidentity <> '' LOOP
        EXECUTE format('ALTER SEQUENCE %s RENAME TO %I', pg_get_serial_sequence(tbl, r.attname), tbl || '_' || r.attname || '_seq');
        EXECUTE format('SELECT setval(%L, coalesce((SELECT max(%I) FROM %I), 0) + 1, false)',
                       pg_get_serial_sequence(tbl, r.attname), r.attname, tbl);
    END LOOP;
    FOREACH statement IN ARRAY rebuild || restore LOOP
        EXECUTE statement;
    END LOOP;
END;
$$;

SELECT pg_temp.partition_table('articles', 'board_id', 'LIST');
SELECT pg_temp.partition_table('article_comments', 'board_id', 'LIST');
SELECT pg_temp.partition_table('article_votes', 'board_id', 'LIST');
SELECT pg_temp.partition_table('article_attachments', 'board_id', 'LIST');

SELECT pg_temp.partition_table('admin_audit_logs', 'created_at', 'RANGE');
SELECT pg_temp.partition_table('member_audit_logs', 'created_at', 'RANGE');
SELECT pg_temp.partition_table('board_audit_logs', 'created_at', 'RANGE');
SELECT pg_temp.partition_table('security_audit_logs', 'created_at', 'RANGE');
SELECT pg_temp.partition_table('visit_logs', 'visit_date', 'RANGE');
SELECT pg_temp.partition_table('search_logs', 'created_at', 'RANGE');
SELECT pg_temp.partition_table('attachment_downloads', 'created_at', 'RANGE');

DROP FUNCTION pg_temp.partition_table(text, text, text);
