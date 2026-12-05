package com.javaboard.service.poll;

import com.javaboard.domain.poll.PollVote;
import com.javaboard.repository.poll.PollVoteRepository;
import com.javaboard.service.member.MemberDataCleaner;
import org.springframework.stereotype.Component;

import java.util.List;

/** A purged member's poll votes go (the counts are computed from the votes, so they follow). */
@Component
public class PollMemberCleaner implements MemberDataCleaner {

    private final PollVoteRepository votes;

    public PollMemberCleaner(PollVoteRepository votes) {
        this.votes = votes;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(PollVote.class);
    }

    @Override
    public void clean(Long userId) {
        votes.deleteChoicesBy(userId);
        votes.deleteVotesBy(userId);
    }
}
