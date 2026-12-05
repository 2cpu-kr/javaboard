package com.javaboard.service.member;

import com.javaboard.domain.member.MemberStatus;
import com.javaboard.repository.member.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * How members are named next to what they wrote (board posts, comments): their nickname, or {@value #GONE} once
 * they have withdrawn or been purged. Other modules use this instead of reading member profiles themselves.
 */
@Service
public class MemberDisplayNames {

    public static final String GONE = "탈퇴한 회원";

    private final UserProfileRepository profiles;

    public MemberDisplayNames(UserProfileRepository profiles) {
        this.profiles = profiles;
    }

    /** The name of each id in one query; ids without an active profile (and {@code null}) map to {@value #GONE}. */
    @Transactional(readOnly = true)
    public Map<Long, String> of(Collection<Long> userIds) {
        var ids = userIds.stream().filter(Objects::nonNull).distinct().toList();
        var names = new HashMap<Long, String>();
        if (!ids.isEmpty()) {
            for (var row : profiles.findNicknames(ids)) {
                names.put((Long) row[0], row[2] == MemberStatus.WITHDRAWN ? GONE : (String) row[1]);
            }
        }
        return names;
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
