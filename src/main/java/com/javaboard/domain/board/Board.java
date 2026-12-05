package com.javaboard.domain.board;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * One board ({@code boards}) in a {@link BoardGroup}. The code (the board's address, {@code /boards/<code>}) is
 * fixed once created. Who may read, write, reply, comment or manage is set in {@code acl_policies} as resource
 * {@code BOARD} + id; while the board has no rules of its own it follows its group's.
 */
@Entity
@Table(name = "boards")
public class Board {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_group_id", nullable = false)
    private BoardGroup group;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(name = "page_rows", nullable = false)
    private Integer pageRows = 20;

    @Enumerated(EnumType.STRING)
    @Column(name = "deleted_comment_display", nullable = false, length = 20)
    private DeletedCommentDisplay deletedCommentDisplay = DeletedCommentDisplay.SHOW_TEXT;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "use_recommend", nullable = false)
    private Boolean useRecommend = false;

    @Column(name = "use_disrecommend", nullable = false)
    private Boolean useDisrecommend = false;

    @Column(name = "show_votes_in_list", nullable = false)
    private Boolean showVotesInList = false;

    @Column(name = "use_report", nullable = false)
    private Boolean useReport = false;

    @Column(name = "use_poll", nullable = false)
    private Boolean usePoll = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Board() {
    }

    public Board(BoardGroup group, String code, BoardSettings settings) {
        this.code = code;
        change(group, settings);
    }

    @PrePersist
    protected void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    /** Everything but the code, which never changes. */
    public void change(BoardGroup group, BoardSettings settings) {
        this.group = group;
        this.name = settings.name();
        this.description = settings.description();
        this.pageRows = settings.pageRows();
        this.deletedCommentDisplay = settings.deletedCommentDisplay();
        this.sortOrder = settings.sortOrder();
        this.active = settings.active();
        this.useRecommend = settings.voting().recommend();
        this.useDisrecommend = settings.voting().disrecommend();
        this.showVotesInList = settings.voting().showInList();
        this.useReport = settings.reports();
        this.usePoll = settings.polls();
    }

    public Long getId() { return id; }
    public BoardGroup getGroup() { return group; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getPageRows() { return pageRows; }
    public DeletedCommentDisplay getDeletedCommentDisplay() { return deletedCommentDisplay; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return Boolean.TRUE.equals(active); }
    public BoardVoting getVoting() {
        return new BoardVoting(Boolean.TRUE.equals(useRecommend), Boolean.TRUE.equals(useDisrecommend),
                Boolean.TRUE.equals(showVotesInList));
    }
    /** Members may report its posts and comments. */
    public boolean isReportable() { return Boolean.TRUE.equals(useReport); }
    /** Authors may add a poll to their posts (existing polls stay when it is switched off). */
    public boolean allowsPolls() { return Boolean.TRUE.equals(usePoll); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
