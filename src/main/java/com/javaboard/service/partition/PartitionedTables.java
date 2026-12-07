package com.javaboard.service.partition;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The partitioned tables of the current schema, read from the PostgreSQL catalog, so a table partitioned by a new
 * migration is kept up without a list in the code. Nothing on other databases (the H2 tests), which have no partitions.
 */
@Component
public class PartitionedTables {

    private static final String QUERY = """
            SELECT c.relname AS name, a.attname AS key_column, p.partstrat AS strategy
            FROM pg_partitioned_table p
            JOIN pg_class c ON c.oid = p.partrelid
            JOIN pg_namespace n ON n.oid = c.relnamespace
            JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum = p.partattrs[0]
            WHERE n.nspname = current_schema() AND NOT c.relispartition
            ORDER BY c.relname""";

    private final JdbcTemplate jdbc;
    private volatile Boolean postgres;

    public PartitionedTables(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PartitionedTable> all() {
        if (!postgres()) {
            return List.of();
        }
        return jdbc.query(QUERY, (row, n) -> new PartitionedTable(row.getString("name"), row.getString("key_column"),
                "l".equals(row.getString("strategy"))));
    }

    public List<PartitionedTable> byBoard() {
        return all().stream().filter(PartitionedTable::byList).toList();
    }

    public List<PartitionedTable> byMonth() {
        return all().stream().filter(table -> !table.byList()).toList();
    }

    /** Whether the table exists in the current schema. */
    public boolean exists(String table) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT to_regclass(?) IS NOT NULL", Boolean.class, quote(table)));
    }

    /** Runs DDL in the caller's transaction, if any. */
    public void execute(String sql) {
        jdbc.execute(sql);
    }

    /** A quoted identifier; table names come from the catalog and the code, never from requests. */
    public static String quote(String identifier) {
        return '"' + identifier.replace("\"", "\"\"") + '"';
    }

    private boolean postgres() {
        if (postgres == null) {
            postgres = "PostgreSQL".equals(jdbc.execute((ConnectionCallback<String>) connection ->
                    connection.getMetaData().getDatabaseProductName()));
        }
        return postgres;
    }
}
