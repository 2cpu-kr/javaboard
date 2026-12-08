package com.javaboard.domain.popup;

/** Who sees a popup: everyone, visitors who are not signed in, or signed-in accounts (members and administrators). */
public enum PopupAudience {
    ALL("모두"),
    VISITOR("비회원"),
    MEMBER("회원");

    private final String label;

    PopupAudience(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean shows(boolean signedIn) {
        return this == ALL || (this == MEMBER) == signedIn;
    }
}
