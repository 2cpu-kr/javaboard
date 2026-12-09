package com.javaboard.service.point;

import com.javaboard.domain.member.User;
import com.javaboard.domain.point.PointEntryType;
import com.javaboard.domain.point.PointHistory;
import com.javaboard.domain.point.PointOnce;
import com.javaboard.domain.point.PointOnceId;
import com.javaboard.domain.point.PointReason;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.point.PointHistoryRepository;
import com.javaboard.repository.point.PointOnceRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * The one place that changes a member's points ({@code users.points}) and writes {@code point_histories}, in the
 * caller's transaction with the member's row locked, so changes to one member never interleave. What is earned is
 * spent oldest-expiring first ({@code remaining_points}); a positive entry first pays back a negative balance, and a
 * charge or take-back larger than what is left makes the balance negative. Earned points stay valid for
 * {@code point.expire_days} from when they are earned.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class PointLedger {

    private final EntityManager entityManager;
    private final PointHistoryRepository histories;
    private final PointOnceRepository onces;
    private final PointSettings settings;

    public PointLedger(EntityManager entityManager, PointHistoryRepository histories, PointOnceRepository onces,
                       PointSettings settings) {
        this.entityManager = entityManager;
        this.histories = histories;
        this.onces = onces;
        this.settings = settings;
    }

    /**
     * Applies the change; empty when there is nothing to do (zero points, a gone member, or a once-only change the
     * member already had). A {@link PointChange#requireBalance} charge the member cannot pay fails with 403.
     */
    public Optional<PointHistory> apply(PointChange change) {
        if (change.delta() == 0) {
            return Optional.empty();
        }
        var user = lock(change.userId());
        if (user == null) {
            return Optional.empty();
        }
        var once = change.once() ? new PointOnceId(user.getId(), change.reason(), change.refId()) : null;
        if (once != null && onces.existsById(once)) {
            return Optional.empty();
        }
        if (change.requireBalance() && change.delta() < 0 && user.getPoints() + change.delta() < 0) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "포인트가 부족합니다. (필요 " + -change.delta()
                    + "점, 보유 " + user.getPoints() + "점)");
        }
        if (once != null) {
            onces.save(new PointOnce(once));
        }
        return Optional.of(write(user, change));
    }

    /**
     * Takes back what the member still holds from one reason and target (what was given, less what was already taken
     * back), as a {@link PointEntryType#CANCEL} entry; nothing when it was never given or already taken back.
     */
    public Optional<PointHistory> takeBack(Long userId, PointReason reason, String refId, Long boardId) {
        var user = lock(userId);
        if (user == null) {
            return Optional.empty();
        }
        long held = histories.sumFor(userId, reason.refType(), refId, reason.name());
        if (held == 0) {
            return Optional.empty();
        }
        return Optional.of(write(user, new PointChange(userId, PointEntryType.CANCEL, -held, reason, refId, boardId,
                reason.label() + " 회수", false, false)));
    }

    /** What one reason and target add up to for the member (e.g. a Q&A reward still held, negative). */
    public long total(Long userId, PointReason reason, String refId) {
        return histories.sumFor(userId, reason.refType(), refId, reason.name());
    }

    /**
     * Ends the validity of the member's entries due by {@code now} (spent ones too, so they are not due again): what is
     * left of each goes, as an {@link PointEntryType#EXPIRE} entry. Returns how much went.
     */
    public long expire(Long userId, Instant now) {
        var user = lock(userId);
        if (user == null) {
            return 0;
        }
        long total = 0;
        for (var entry : histories.findDueOf(userId, now)) {
            long left = entry.expire();
            if (left > 0) {
                total += left;
                user.setPoints(user.getPoints() - left);
                histories.save(new PointHistory(user, PointEntryType.EXPIRE, -left, user.getPoints(), 0,
                        PointReason.EXPIRE.label(), PointReason.EXPIRE, String.valueOf(entry.getId()),
                        entry.getBoardId(), null));
            }
        }
        return total;
    }

    private PointHistory write(User user, PointChange change) {
        long delta = change.delta();
        long after = user.getPoints() + delta;
        long remaining = 0;
        Instant expiresAt = null;
        if (delta > 0) {
            remaining = Math.min(delta, Math.max(0, after));
            int days = settings.expireDays();
            expiresAt = days > 0 ? Instant.now().plus(Duration.ofDays(days)) : null;
        } else {
            long wanted = -delta;
            for (var entry : histories.findSpendable(user.getId())) {
                wanted -= entry.spend(wanted);
                if (wanted == 0) {
                    break;
                }
            }
        }
        user.setPoints(after);
        return histories.save(new PointHistory(user, change.type(), delta, after, remaining, change.text(),
                change.reason(), change.refId(), change.boardId(), expiresAt));
    }

    /** The member's row, re-read and locked until the transaction ends; {@code null} when the member is gone. */
    private User lock(Long userId) {
        var user = entityManager.find(User.class, userId);
        if (user == null) {
            return null;
        }
        entityManager.flush();
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }
}
