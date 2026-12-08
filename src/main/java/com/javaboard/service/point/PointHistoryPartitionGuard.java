package com.javaboard.service.point;

import com.javaboard.service.partition.PartitionDropGuard;
import com.javaboard.service.partition.PartitionedTable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

import static com.javaboard.service.partition.PartitionedTables.quote;

/**
 * Keeps the months of {@code point_histories} (V30) that still hold points not yet spent or expired
 * ({@code remaining_points}): spending and expiry read them, so dropping them would change members' balances.
 */
@Component
public class PointHistoryPartitionGuard implements PartitionDropGuard {

    static final String TABLE = "point_histories";
    public static final String REFUSED = "아직 쓰거나 만료되지 않은 포인트가 남아 있어 지울 수 없습니다.";

    private final JdbcTemplate jdbc;

    public PointHistoryPartitionGuard(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<String> refusal(PartitionedTable table, String partition) {
        if (!TABLE.equals(table.name())) {
            return Optional.empty();
        }
        var unspent = jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM " + quote(partition)
                + " WHERE remaining_points > 0)", Boolean.class);
        return Boolean.TRUE.equals(unspent) ? Optional.of(REFUSED) : Optional.empty();
    }
}
