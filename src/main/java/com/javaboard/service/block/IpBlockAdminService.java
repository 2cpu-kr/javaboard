package com.javaboard.service.block;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.security.AccessBlock;
import com.javaboard.dto.block.IpBlockAdminView;
import com.javaboard.dto.block.IpBlockRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.security.AccessBlockRepository;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.settings.DisplayTime;
import com.javaboard.service.settings.ServiceTimeZone;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * IP blocks on the admin menu {@value #MENU}: IPv4 addresses and ranges ({@link IpRange}) refused on the public site
 * by {@code IpBlockFilter}. A range is stored once ({@code uq_access_block}); an end day blocks through that day in the
 * service time zone. Every change is audited in the same transaction and refreshes {@link BlockedAddresses}.
 */
@Service
public class IpBlockAdminService {

    public static final String MENU = "ip-blocks";

    private final AccessBlockRepository blocks;
    private final AuditRecorder auditRecorder;
    private final DisplayTime displayTime;
    private final ServiceTimeZone serviceTimeZone;
    private final ApplicationEventPublisher events;

    public IpBlockAdminService(AccessBlockRepository blocks, AuditRecorder auditRecorder, DisplayTime displayTime,
                               ServiceTimeZone serviceTimeZone, ApplicationEventPublisher events) {
        this.blocks = blocks;
        this.auditRecorder = auditRecorder;
        this.displayTime = displayTime;
        this.serviceTimeZone = serviceTimeZone;
        this.events = events;
    }

    /** Every IP block, newest first; {@code viewerAddress} marks the ones covering the administrator's own address. */
    @Transactional(readOnly = true)
    public List<IpBlockAdminView> findAll(String viewerAddress) {
        var now = Instant.now();
        return blocks.findByBlockTypeOrderByIdDesc(AccessBlock.TYPE_IP).stream()
                .flatMap(block -> IpRange.parse(block.getBlockValue()).map(range -> toView(block, range, viewerAddress, now)).stream())
                .toList();
    }

    @Transactional
    public IpBlockAdminView create(IpBlockRequest request, String viewerAddress) {
        var range = range(request);
        requireFree(range, null);
        var block = blocks.saveAndFlush(new AccessBlock(AccessBlock.TYPE_IP, range.toString(), request.reason(),
                endOf(request.expiresOn())));
        auditRecorder.recordAdminAction(AuditAction.IP_BLOCK_CREATE, String.valueOf(block.getId()));
        events.publishEvent(new AccessBlocksChangedEvent());
        return toView(block, range, viewerAddress, Instant.now());
    }

    @Transactional
    public IpBlockAdminView update(Long id, IpBlockRequest request, String viewerAddress) {
        var block = find(id);
        var range = range(request);
        requireFree(range, id);
        block.change(range.toString(), request.reason(), endOf(request.expiresOn()));
        blocks.flush();
        auditRecorder.recordAdminAction(AuditAction.IP_BLOCK_UPDATE, String.valueOf(id));
        events.publishEvent(new AccessBlocksChangedEvent());
        return toView(block, range, viewerAddress, Instant.now());
    }

    @Transactional
    public void delete(Long id) {
        blocks.delete(find(id));
        auditRecorder.recordAdminAction(AuditAction.IP_BLOCK_DELETE, String.valueOf(id));
        events.publishEvent(new AccessBlocksChangedEvent());
    }

    private AccessBlock find(Long id) {
        return blocks.findByIdAndBlockType(id, AccessBlock.TYPE_IP)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "IP 차단을 찾을 수 없습니다."));
    }

    private static IpRange range(IpBlockRequest request) {
        return IpRange.parse(request.address())
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "address", IpRange.INVALID));
    }

    private void requireFree(IpRange range, Long ownId) {
        blocks.findByBlockTypeAndBlockValue(AccessBlock.TYPE_IP, range.toString())
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new BusinessException(HttpStatus.CONFLICT, "address", "이미 등록된 IP 대역입니다: " + range);
                });
    }

    /** The end of {@code day} in the service time zone (blocked through that day); {@code null} for no end. */
    private Instant endOf(LocalDate day) {
        return day == null ? null : day.plusDays(1).atStartOfDay(serviceTimeZone.zone()).toInstant();
    }

    private IpBlockAdminView toView(AccessBlock block, IpRange range, String viewerAddress, Instant now) {
        var expires = block.getExpiresAt();
        return new IpBlockAdminView(block.getId(), range.toString(), range.first(), range.last(), range.size(),
                block.getReason(), expires == null ? null : displayTime.formatDate(expires.minusSeconds(1)),
                block.activeAt(now), range.contains(viewerAddress), displayTime.format(block.getCreatedAt()));
    }
}
