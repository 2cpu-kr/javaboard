-- PostgreSQL only (H2 skips it). point_histories becomes partitioned by month like the audit logs (V26: RANGE on
-- created_at, partitions point_histories_pYYYYMM from the oldest row's month, or last month, to 12 months ahead; the
-- application keeps 12 months ahead from then on, service/partition/MonthlyPartitions). The primary key becomes
-- (id, created_at); rows and ids are kept.
CREATE TABLE point_histories_new (LIKE point_histories INCLUDING DEFAULTS INCLUDING CONSTRAINTS INCLUDING IDENTITY)
    PARTITION BY RANGE (created_at);

DO $$
DECLARE
    m date := date_trunc('month', least(coalesce((SELECT min(created_at) FROM point_histories), LOCALTIMESTAMP),
                                        LOCALTIMESTAMP - interval '1 month'))::date;
    last_month date := (date_trunc('month', LOCALTIMESTAMP) + interval '12 months')::date;
BEGIN
    WHILE m <= last_month LOOP
        EXECUTE format('CREATE TABLE %I PARTITION OF point_histories_new FOR VALUES FROM (%L) TO (%L)',
                       'point_histories_p' || to_char(m, 'YYYYMM'), m, (m + interval '1 month')::date);
        m := (m + interval '1 month')::date;
    END LOOP;
END;
$$;

INSERT INTO point_histories_new SELECT * FROM point_histories;
DROP TABLE point_histories;
ALTER TABLE point_histories_new RENAME TO point_histories;
DO $$
BEGIN
    EXECUTE format('ALTER SEQUENCE %s RENAME TO point_histories_id_seq', pg_get_serial_sequence('point_histories', 'id'));
END;
$$;
SELECT setval(pg_get_serial_sequence('point_histories', 'id'), coalesce((SELECT max(id) FROM point_histories), 0) + 1, false);

ALTER TABLE point_histories ADD CONSTRAINT point_histories_pkey PRIMARY KEY (id, created_at);
ALTER TABLE point_histories ADD CONSTRAINT fk_point_histories_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE;
CREATE INDEX idx_point_histories_user_created ON point_histories (user_id, created_at);
CREATE INDEX idx_point_histories_ref_lookup ON point_histories (user_id, ref_type, ref_id, ref_action);
CREATE INDEX idx_point_histories_expire_lookup ON point_histories (expired, expires_at);
CREATE INDEX idx_point_histories_board ON point_histories (board_id, created_at);
CREATE INDEX idx_point_histories_created ON point_histories (created_at);
