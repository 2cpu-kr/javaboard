package com.javaboard.domain.popular;

/** Which of its board's criteria made a post popular. */
public enum PopularReason {
    RECOMMEND("추천"),
    VIEW("조회");

    private final String label;

    PopularReason(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
