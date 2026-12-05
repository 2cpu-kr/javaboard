package com.javaboard.domain.poll;

/** When a poll's counts show (stored in {@code polls.result_visibility}); after the poll ends everyone sees them. */
public enum PollResultVisibility {
    ALWAYS("즉시 공개", "투표 전에도 누구나 결과를 볼 수 있습니다."),
    AFTER_VOTE("투표 참여 후 공개", "투표한 회원만 결과를 볼 수 있고, 마감 후에는 누구나 볼 수 있습니다."),
    AFTER_CLOSE("마감 후 공개", "마감 전에는 누구도 결과를 볼 수 없습니다.");

    private final String label;
    private final String description;

    PollResultVisibility(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() { return label; }
    public String description() { return description; }

    /** Whether a viewer sees the counts now. */
    public boolean shows(boolean closed, boolean voted) {
        return closed || this == ALWAYS || (this == AFTER_VOTE && voted);
    }
}
