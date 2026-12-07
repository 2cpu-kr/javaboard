package com.javaboard.service.member.level;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.member.MemberLevel;
import com.javaboard.dto.member.level.LevelIconView;
import com.javaboard.dto.member.level.MemberLevelRequest;
import com.javaboard.dto.member.level.MemberLevelView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.member.MemberLevelRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.audit.AuditRecorder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The admin levels page: the highest level, and each level's name and icon. Lowering the highest level is refused
 * while anything ({@link MemberLevelUsage}) still uses a level above it; nothing is moved for the administrator.
 * Raising it adds levels named "레벨 n". Audited in the same transaction.
 */
@Service
public class MemberLevelAdminService {

    private final MemberLevelRepository levels;
    private final UserRepository users;
    private final List<MemberLevelUsage> usages;
    private final LevelIconStore icons;
    private final CurrentAdmin currentAdmin;
    private final AuditRecorder auditRecorder;
    private final ApplicationEventPublisher events;

    public MemberLevelAdminService(MemberLevelRepository levels, UserRepository users, List<MemberLevelUsage> usages,
                                   LevelIconStore icons, CurrentAdmin currentAdmin, AuditRecorder auditRecorder,
                                   ApplicationEventPublisher events) {
        this.levels = levels;
        this.users = users;
        this.usages = usages;
        this.icons = icons;
        this.currentAdmin = currentAdmin;
        this.auditRecorder = auditRecorder;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<MemberLevelView> list() {
        var counts = new HashMap<Integer, Long>();
        for (var row : users.countMembersByLevel()) {
            counts.put(((Number) row[0]).intValue(), ((Number) row[1]).longValue());
        }
        return levels.findAllByOrderByLevelNoAsc().stream().map(level -> new MemberLevelView(level.getLevelNo(),
                level.getName(), level.getIconFile(), icons.urlOf(level.getIconFile()),
                counts.getOrDefault(level.getLevelNo(), 0L))).toList();
    }

    /** Sets the highest level (2 to 100); 409 listing what still uses a level above a lower one. */
    @Transactional
    public List<MemberLevelView> setHighest(int highest) {
        currentAdmin.require();
        if (highest <= MemberLevels.VISITOR || highest > MemberLevels.LIMIT) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "highest", "최고 레벨은 2~100이어야 합니다.");
        }
        int current = (int) levels.count();
        if (highest < current) {
            var inUse = usages.stream().map(usage -> usage.above(highest)).flatMap(Optional::stream).toList();
            if (!inUse.isEmpty()) {
                throw new BusinessException(HttpStatus.CONFLICT, "highest", "레벨 " + (highest + 1)
                        + " 이상을 쓰는 곳이 있어 낮출 수 없습니다: " + String.join(", ", inUse));
            }
            var removed = levels.findByLevelNoGreaterThan(highest);
            removed.forEach(level -> icons.deleteAfterCommit(level.getIconFile()));
            levels.deleteAll(removed);
        } else if (highest > current) {
            levels.saveAll(IntStream.rangeClosed(current + 1, highest)
                    .mapToObj(level -> new MemberLevel(level, MemberLevels.defaultName(level))).toList());
        }
        if (highest != current) {
            auditRecorder.recordAdminAction(AuditAction.LEVEL_HIGHEST_UPDATE, String.valueOf(highest),
                    "from=" + current + ",to=" + highest);
            events.publishEvent(new MemberLevelsChangedEvent());
        }
        return list();
    }

    /** Renames a level and sets or removes its icon; a replaced icon's file goes once the change commits. */
    @Transactional
    public MemberLevelView update(int levelNo, MemberLevelRequest request) {
        currentAdmin.require();
        var level = levels.findById(levelNo)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "레벨을 찾을 수 없습니다."));
        if (request.iconFile() != null && !request.iconFile().equals(level.getIconFile())
                && !icons.exists(request.iconFile())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "iconFile", "아이콘을 다시 올려 주세요.");
        }
        var changed = new ArrayList<String>();
        if (!request.name().equals(level.getName())) {
            changed.add("name");
        }
        if (!Objects.equals(request.iconFile(), level.getIconFile())) {
            changed.add("icon");
            icons.deleteAfterCommit(level.getIconFile());
        }
        if (!changed.isEmpty()) {
            level.change(request.name(), request.iconFile());
            auditRecorder.recordAdminAction(AuditAction.LEVEL_UPDATE, String.valueOf(levelNo),
                    "changed=" + String.join(",", changed));
            events.publishEvent(new MemberLevelsChangedEvent());
        }
        return list().stream().filter(view -> view.level() == levelNo).findFirst().orElseThrow();
    }

    /** Keeps an uploaded icon; it is used once a level is saved with its name. */
    public LevelIconView uploadIcon(MultipartFile file) {
        String name = icons.store(file);
        return new LevelIconView(name, icons.urlOf(name));
    }
}
