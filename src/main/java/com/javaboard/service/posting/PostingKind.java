package com.javaboard.service.posting;

import com.javaboard.domain.audit.AuditAction;

import java.util.List;

/** What members write that is limited: posts (with replies), comments and messages (only the wait after sign-up). */
public enum PostingKind {
    ARTICLE("글", "글을", "글이", List.of(AuditAction.ARTICLE_CREATE, AuditAction.ARTICLE_REPLY)),
    COMMENT("댓글", "댓글을", "댓글이", List.of(AuditAction.COMMENT_CREATE)),
    MESSAGE("쪽지", "쪽지를", "쪽지가", List.of());

    private final String label;
    private final String object;
    private final String subject;
    private final List<AuditAction> actions;

    PostingKind(String label, String object, String subject, List<AuditAction> actions) {
        this.label = label;
        this.object = object;
        this.subject = subject;
        this.actions = actions;
    }

    public String label() {
        return label;
    }

    /** The name with its object particle, e.g. "글을". */
    public String object() {
        return object;
    }

    /** The name with its subject particle, e.g. "글이". */
    public String subject() {
        return subject;
    }

    /** The board audit actions counted for it. */
    public List<String> actions() {
        return actions.stream().map(AuditAction::name).toList();
    }
}
