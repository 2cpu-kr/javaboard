package com.javaboard.service.attendance;

import com.javaboard.domain.attendance.AttendanceCheck;
import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.User;
import com.javaboard.domain.point.PointReason;
import com.javaboard.exception.BusinessException;
import com.javaboard.config.StorageTimeZone;
import com.javaboard.repository.attendance.AttendanceCheckRepository;
import com.javaboard.service.audit.AuditRecorder;
import com.javaboard.service.point.PointChange;
import com.javaboard.service.point.PointLedger;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Attending (once a day per member, storage time zone) and deleting a greeting. The arrival rank is the day's count
 * so far plus one (deleted greetings keep their slot); two members arriving together collide on the unique rank and
 * the later one simply tries again. Days in a row continue from yesterday's attendance unless its greeting was
 * deleted. A member deleting their greeting loses all its points (the balance may go negative); an administrator's
 * deletion leaves them, as on boards. Either way the day stays used.
 */
@Service
public class AttendanceService {

    public static final String OFF = "출석체크를 쓰지 않습니다.";
    public static final String ALREADY = "오늘은 이미 출석했습니다.";
    public static final String ADMINS_DO_NOT_ATTEND = "관리자 계정은 출석하지 않습니다.";
    public static final String BUSY = "출석하는 사람이 많습니다. 다시 시도하세요.";
    public static final String NOT_FOUND = "덕담을 찾을 수 없습니다.";
    private static final int ATTEMPTS = 5;

    private final AttendanceRules rules;
    private final AttendanceSettings settings;
    private final AttendanceCheckRepository checks;
    private final EntityManager entityManager;
    private final PointLedger ledger;
    private final AuditRecorder auditRecorder;
    private final StorageTimeZone storageTimeZone;
    private final TransactionTemplate transactions;

    public AttendanceService(AttendanceRules rules, AttendanceSettings settings, AttendanceCheckRepository checks,
                             EntityManager entityManager, PointLedger ledger, AuditRecorder auditRecorder,
                             StorageTimeZone storageTimeZone, TransactionTemplate transactions) {
        this.rules = rules;
        this.settings = settings;
        this.checks = checks;
        this.entityManager = entityManager;
        this.ledger = ledger;
        this.auditRecorder = auditRecorder;
        this.storageTimeZone = storageTimeZone;
        this.transactions = transactions;
    }

    /** Today's date in the storage time zone, which decides what "once a day" and "in a row" mean. */
    public LocalDate today() {
        return LocalDate.now(storageTimeZone.zone());
    }

    /** Records today's attendance with its points; 409 when the member already attended today. */
    public AttendanceCheck attend(Long userId, boolean administrator, String input) {
        if (!settings.enabled()) {
            throw new BusinessException(HttpStatus.NOT_FOUND, OFF);
        }
        if (administrator) {
            throw new BusinessException(HttpStatus.FORBIDDEN, ADMINS_DO_NOT_ATTEND);
        }
        rules.requirePointsOn();
        var greeting = rules.greeting(input);
        var today = today();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            try {
                return transactions.execute(status -> insert(userId, today, greeting));
            } catch (DataIntegrityViolationException collision) {
                if (checks.findByUser_IdAndCheckDate(userId, today).isPresent()) {
                    throw new BusinessException(HttpStatus.CONFLICT, ALREADY);
                }
            }
        }
        throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, BUSY);
    }

    private AttendanceCheck insert(Long userId, LocalDate today, String greeting) {
        if (checks.findByUser_IdAndCheckDate(userId, today).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, ALREADY);
        }
        int rank = Math.toIntExact(checks.countByCheckDate(today) + 1);
        int daysInRow = checks.findByUser_IdAndCheckDate(userId, today.minusDays(1)).filter(check -> !check.isDeleted())
                .map(check -> check.getStreakDays() + 1).orElse(1);
        var points = rules.draw(greeting, rank, daysInRow);
        var check = checks.saveAndFlush(new AttendanceCheck(entityManager.getReference(User.class, userId), today,
                greeting, points));
        ledger.apply(PointChange.once(userId, points.total(), PointReason.ATTENDANCE, String.valueOf(check.getId()), null));
        return check;
    }

    /** The member deletes their own greeting; its points are taken back. */
    @Transactional
    public void deleteOwn(Long userId, Long id) {
        var check = checks.findById(id).filter(found -> found.getUser().getId().equals(userId) && !found.isDeleted())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, NOT_FOUND));
        check.delete(Instant.now());
        ledger.takeBack(userId, PointReason.ATTENDANCE, String.valueOf(id), null);
        auditRecorder.recordMemberAction(AuditAction.ATTENDANCE_DELETE, check.getUser(), "id=" + id);
    }

    /** An administrator deletes a greeting; the member keeps its points. */
    @Transactional
    public void deleteByAdministrator(Long id) {
        var check = checks.findById(id).filter(found -> !found.isDeleted())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, NOT_FOUND));
        check.delete(Instant.now());
        auditRecorder.recordAdminAction(AuditAction.ATTENDANCE_ADMIN_DELETE, String.valueOf(id));
    }
}
