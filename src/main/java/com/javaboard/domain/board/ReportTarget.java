package com.javaboard.domain.board;

/** What a report is about ({@code board_reports.target_type}, CHECK constraint in V17). */
public enum ReportTarget {
    ARTICLE("게시글"), COMMENT("댓글");

    private final String label;

    ReportTarget(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
