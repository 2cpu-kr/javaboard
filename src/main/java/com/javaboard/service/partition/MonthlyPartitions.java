package com.javaboard.service.partition;

import com.javaboard.config.StorageTimeZone;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import static com.javaboard.service.partition.PartitionedTables.quote;

/**
 * Keeps the partitions of the tables partitioned by month (V26: audit logs, visits, searches, downloads) made from
 * the current month to {@link #MONTHS_AHEAD} months ahead, at startup and every night, so writing a log never meets
 * a missing month. Months are those of the storage time zone, the zone stored times are written in.
 */
@Component
public class MonthlyPartitions {

    public static final int MONTHS_AHEAD = 12;
    private static final DateTimeFormatter SUFFIX = DateTimeFormatter.ofPattern("yyyyMM");

    private final PartitionedTables tables;
    private final StorageTimeZone storageTimeZone;

    public MonthlyPartitions(PartitionedTables tables, StorageTimeZone storageTimeZone) {
        this.tables = tables;
        this.storageTimeZone = storageTimeZone;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 3 * * *", zone = "${" + StorageTimeZone.PROPERTY + ":Asia/Seoul}")
    public void ensure() {
        var first = YearMonth.now(storageTimeZone.zone());
        for (var table : tables.byMonth()) {
            for (int ahead = 0; ahead <= MONTHS_AHEAD; ahead++) {
                create(table, first.plusMonths(ahead));
            }
        }
    }

    /** The partition name of a month: {@code security_audit_logs_p202612}. */
    public static String partition(PartitionedTable table, YearMonth month) {
        return table.name() + "_p" + month.format(SUFFIX);
    }

    private void create(PartitionedTable table, YearMonth month) {
        tables.execute("CREATE TABLE IF NOT EXISTS " + quote(partition(table, month)) + " PARTITION OF "
                + quote(table.name()) + " FOR VALUES FROM ('" + month.atDay(1) + "') TO ('"
                + month.plusMonths(1).atDay(1) + "')");
    }
}
