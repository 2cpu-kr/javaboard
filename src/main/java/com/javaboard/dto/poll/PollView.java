package com.javaboard.dto.poll;

import java.util.List;

/**
 * A post's poll as its page shows it to one viewer. {@code options[].votes} and {@code percent} are filled only when
 * {@code resultsShown}; {@code mine} marks what the viewer chose even before results show.
 *
 * @param state       {@code UPCOMING}, {@code OPEN} or {@code CLOSED}
 * @param editLocked  members voted, so only the end may change
 */
public record PollView(String title, String startsAt, String endsAt, String state, String stateLabel, String method,
                       int maxChoices, String visibility, String visibilityNote, long voters, boolean resultsShown,
                       List<Option> options, boolean voted, boolean canVote, boolean canEdit, boolean editLocked,
                       boolean canClose, boolean canDelete) {

    public record Option(Long id, String label, Long votes, int percent, boolean mine) {
    }

    public boolean open() {
        return "OPEN".equals(state);
    }
}
