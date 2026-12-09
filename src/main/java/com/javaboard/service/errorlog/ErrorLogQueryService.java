package com.javaboard.service.errorlog;

import com.javaboard.config.StorageTimeZone;
import com.javaboard.domain.errorlog.ServerError;
import com.javaboard.dto.common.StatsMonth;
import com.javaboard.dto.errorlog.NotFoundView;
import com.javaboard.dto.errorlog.ServerErrorView;
import com.javaboard.repository.errorlog.NotFoundLogRepository;
import com.javaboard.repository.errorlog.ServerErrorRepository;
import com.javaboard.service.block.BlockedAddresses;
import com.javaboard.service.member.MemberDisplayNames;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;

/**
 * The error records for administrators (menu {@value #MENU}): server errors newest first, and per month the client
 * addresses that asked for addresses without a page, most first, with whether an IP block covers them. A page costs a
 * fixed number of queries.
 */
@Service
public class ErrorLogQueryService {

    public static final String MENU = "error-logs";
    private static final String VISITOR = "-";

    private final ServerErrorRepository errors;
    private final NotFoundLogRepository notFound;
    private final MemberDisplayNames names;
    private final DisplayTime displayTime;
    private final AdminListSettings listSettings;
    private final BlockedAddresses blockedAddresses;
    private final StorageTimeZone storageTimeZone;

    public ErrorLogQueryService(ServerErrorRepository errors, NotFoundLogRepository notFound, MemberDisplayNames names,
                                DisplayTime displayTime, AdminListSettings listSettings,
                                BlockedAddresses blockedAddresses, StorageTimeZone storageTimeZone) {
        this.errors = errors;
        this.notFound = notFound;
        this.names = names;
        this.displayTime = displayTime;
        this.listSettings = listSettings;
        this.blockedAddresses = blockedAddresses;
        this.storageTimeZone = storageTimeZone;
    }

    /** One page (1-based) of server errors. */
    @Transactional(readOnly = true)
    public Page<ServerErrorView> serverErrors(int page) {
        var rows = errors.findAllByOrderByCreatedAtDescIdDesc(request(page));
        var people = names.of(rows.getContent().stream().map(ServerError::getUserId).filter(Objects::nonNull).toList());
        return rows.map(row -> new ServerErrorView(row.getId(), displayTime.format(row.getCreatedAt()), row.getStatus(),
                row.getMethod(), row.getPath(), simpleName(row.getExceptionType()), row.getExceptionType(),
                row.getMessage(), row.getStackTrace(),
                row.getUserId() == null ? VISITOR : MemberDisplayNames.nameOf(people, row.getUserId()),
                row.getIpAddress(), row.getUserAgent()));
    }

    /** The month shown: {@code yyyy-MM}, or this month when none or unreadable. */
    public StatsMonth month(String requested) {
        return StatsMonth.of(requested, LocalDate.now(storageTimeZone.zone()));
    }

    /** One page (1-based) of the month's client addresses that asked for addresses without a page. */
    @Transactional(readOnly = true)
    public Page<NotFoundView> notFound(StatsMonth month, int page) {
        return notFound.findByMonthStartOrderByHitCountDescLastSeenAtDesc(month.firstDay(), request(page))
                .map(row -> new NotFoundView(row.getIpAddress(), row.getHitCount(), row.getLastPath(),
                        row.getUserAgent(), displayTime.format(row.getFirstSeenAt()),
                        displayTime.format(row.getLastSeenAt()), blockedAddresses.isBlocked(row.getIpAddress())));
    }

    private PageRequest request(int page) {
        return PageRequest.of(Math.max(page, 1) - 1, listSettings.pageSize());
    }

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }
}
