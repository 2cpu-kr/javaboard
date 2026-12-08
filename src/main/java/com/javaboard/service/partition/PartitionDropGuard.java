package com.javaboard.service.partition;

import java.util.Optional;

/**
 * A module's say on whether a past month's partition of one of its tables may be dropped: a bean of this type is asked
 * before an administrator's drop (and for the partition list), and a refusal stops it with the reason shown. A table
 * whose rows may all go needs none.
 */
public interface PartitionDropGuard {

    /** Why {@code partition} of {@code table} must stay; empty when this guard has nothing against it. */
    Optional<String> refusal(PartitionedTable table, String partition);
}
