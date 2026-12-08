package com.javaboard.service.member;

import com.javaboard.domain.member.MemberStatus;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.service.member.level.MemberLevels;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * How members are named next to what they wrote (board posts, comments): their nickname and level (administrators
 * count as the highest level, and one without a profile is named {@value #ADMINISTRATOR}), or {@value #GONE} without a level once they have withdrawn or been purged. Other
 * modules use this instead of reading member profiles themselves.
 */
@Service
public class MemberDisplayNames {

    public static final String GONE = "탈퇴한 회원";
    public static final String ADMINISTRATOR = "관리자";

    /** A member as shown next to what they wrote; {@code level} is {@code null} once they are gone. */
    public record Author(String name, Integer level) {

        static final Author NONE = new Author(GONE, null);

        /** The author with this id, {@link #GONE} when there is none. */
        public static Author of(Map<Long, Author> authors, Long userId) {
            return userId == null ? NONE : authors.getOrDefault(userId, NONE);
        }
    }

    private final UserProfileRepository profiles;
    private final MemberLevels levels;
    private final AdminUserRepository admins;

    public MemberDisplayNames(UserProfileRepository profiles, MemberLevels levels, AdminUserRepository admins) {
        this.admins = admins;
        this.profiles = profiles;
        this.levels = levels;
    }

    /** The name of each id in one query; ids without an active profile (and {@code null}) map to {@value #GONE}. */
    @Transactional(readOnly = true)
    public Map<Long, String> of(Collection<Long> userIds) {
        var names = new HashMap<Long, String>();
        authors(userIds).forEach((id, author) -> names.put(id, author.name()));
        return names;
    }

    /** The name and level of each id in one query; ids without an active profile (and {@code null}) are left out. */
    @Transactional(readOnly = true)
    public Map<Long, Author> authors(Collection<Long> userIds) {
        var ids = userIds.stream().filter(Objects::nonNull).distinct().toList();
        var authors = new HashMap<Long, Author>();
        if (!ids.isEmpty()) {
            for (var row : profiles.findNicknames(ids)) {
                boolean admin = ((Number) row[4]).longValue() > 0;
                authors.put((Long) row[0], row[2] == MemberStatus.WITHDRAWN ? Author.NONE
                        : new Author((String) row[1], admin ? levels.highest() : (Integer) row[3]));
            }
            var missing = ids.stream().filter(id -> !authors.containsKey(id)).toList();
            if (!missing.isEmpty()) {
                admins.findLiveUserIds(missing).forEach(id -> authors.put(id, new Author(ADMINISTRATOR, levels.highest())));
            }
        }
        return authors;
    }

    /** The name for one author, {@value #GONE} when there is none. */
    public static String nameOf(Map<Long, String> names, Long userId) {
        return userId == null ? GONE : names.getOrDefault(userId, GONE);
    }

    /** The member with exactly this nickname (who is not withdrawn), for searching what they wrote. */
    @Transactional(readOnly = true)
    public Optional<Long> idOf(String nickname) {
        return profiles.findByNickname(nickname).filter(profile -> profile.getUser().getStatus() != MemberStatus.WITHDRAWN)
                .map(profile -> profile.getUserId());
    }
}
