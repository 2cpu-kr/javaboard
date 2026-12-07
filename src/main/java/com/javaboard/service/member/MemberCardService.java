package com.javaboard.service.member;

import com.javaboard.dto.member.MemberCardView;
import com.javaboard.repository.member.UserGroupMemberRepository;
import com.javaboard.repository.member.UserProfileRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.service.member.level.MemberLevels;
import com.javaboard.domain.member.UserProfile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** The profile card of the signed-in account on the site pages (nickname, username, groups). */
@Service
public class MemberCardService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserGroupMemberRepository membershipRepository;

    private final MemberLevels levels;

    public MemberCardService(UserRepository userRepository, UserProfileRepository profileRepository,
                             UserGroupMemberRepository membershipRepository, MemberLevels levels) {
        this.levels = levels;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.membershipRepository = membershipRepository;
    }

    /** Empty when the account no longer exists. Deactivated groups are left out. */
    @Transactional(readOnly = true)
    public Optional<MemberCardView> card(Long userId, boolean admin) {
        return userRepository.findById(userId).map(user -> {
            var nickname = profileRepository.findById(userId).map(UserProfile::getNickname).orElse(user.getUsername());
            var groups = membershipRepository.findAllByUser_IdInOrderByGroup_IdAsc(List.of(userId)).stream()
                    .map(membership -> MemberViews.group(membership.getGroup()))
                    .filter(group -> group.active())
                    .toList();
            return new MemberCardView(user.getUsername(), nickname, groups, admin,
                    admin ? levels.highest() : user.getMemberLevel());
        });
    }
}
