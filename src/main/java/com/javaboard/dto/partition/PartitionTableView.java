package com.javaboard.dto.partition;

import java.util.List;

/**
 * A partitioned table on the DB partition screen: by month (log tables, past months may be dropped) or by board
 * (posts and what belongs to them, shown only), with its partitions' total row estimate and size.
 */
public record PartitionTableView(String name, boolean byMonth, long rowEstimate, String size, List<PartitionView> partitions) {
}
