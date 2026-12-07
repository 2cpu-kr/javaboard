package com.javaboard.service.partition;

/**
 * A partitioned table of the database (PostgreSQL, V26): partitioned by board ({@code byList}, LIST on
 * {@code board_id}) or by month (RANGE on a time or date {@code column}).
 */
public record PartitionedTable(String name, String column, boolean byList) {

    /** The partition of one board: {@code articles_b12}. */
    public String boardPartition(long boardId) {
        return name + "_b" + boardId;
    }
}
