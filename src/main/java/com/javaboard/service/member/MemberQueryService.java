package com.javaboard.service.member;

import com.javaboard.domain.member.MemberStatus;
import com.javaboard.dto.member.MemberGroupView;
import com.javaboard.dto.member.MemberView;
import com.javaboard.dto.member.WithdrawnMemberView;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.member.UserGroupRepository;
import com.javaboard.service.settings.AdminListSettings;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Member lists for the admin screens. Members are {@code users} rows without an {@code admin_users} row; rows per
 * page come from {@code admin.page_size}, and {@code page} is 1-based. Changes are {@link MemberAdminService}.
 */
@Service
@Transactional(readOnly = true)
public class MemberQueryService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

    private final UserRepository userRepository;
    private final UserGroupRepository groupRepository;
    private final AdminListSettings listSettings;
    private final MemberViews views;

    public MemberQueryService(UserRepository userRepository, UserGroupRepository groupRepository,
                              AdminListSettings listSettings, MemberViews views) {
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.listSettings = listSettings;
        this.views = views;
    }

    /**
     * Members that are not withdrawn, newest first, only those at {@code level} when it is given. Withdrawn members
     * are listed by {@link #findWithdrawnPage}.
     */
    public Page<MemberView> findPage(int page, Integer level) {
        return views.members(level == null
                ? userRepository.findMembersWithStatusNot(MemberStatus.WITHDRAWN, pageRequest(page))
                : userRepository.findMembersWithStatusNotAndLevel(MemberStatus.WITHDRAWN, level, pageRequest(page)));
    }

    /** Withdrawn members, newest sign-up first (same order as the member list). */
    public Page<WithdrawnMemberView> findWithdrawnPage(int page) {
        return views.withdrawn(userRepository.findMembersWithStatus(MemberStatus.WITHDRAWN, pageRequest(page)));
    }

    /** Active member groups, for the create and edit forms. */
    public List<MemberGroupView> findGroups() {
        return groupRepository.findAllByIsActiveTrueOrderByIdAsc().stream().map(MemberViews::group).toList();
    }

    private PageRequest pageRequest(int page) {
        return PageRequest.of(Math.max(page, 1) - 1, listSettings.pageSize(), NEWEST_FIRST);
    }
}
