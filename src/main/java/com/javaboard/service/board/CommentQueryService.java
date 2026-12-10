package com.javaboard.service.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.ArticleComment;
import com.javaboard.domain.board.Board;
import com.javaboard.domain.board.DeletedCommentDisplay;
import com.javaboard.dto.board.ArticleComments;
import com.javaboard.dto.board.BoardPermissions;
import com.javaboard.dto.board.CommentView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.board.ArticleCommentRepository;
import com.javaboard.service.member.MemberDisplayNames;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reading comments: a post's comments in display order (each comment followed by its replies, oldest first) with
 * what the viewer may do on each, and comment counts for lists. Deleted comments that still have replies are shown
 * as "삭제된 댓글입니다." or left out as the board's {@link DeletedCommentDisplay} says; their replies stay either way.
 * A secret comment shows its text only to its author and moderators ({@link SecretAccess}).
 */
@Service
public class CommentQueryService {

    private final ArticleCommentRepository comments;
    private final MemberDisplayNames names;
    private final DisplayTime displayTime;

    public CommentQueryService(ArticleCommentRepository comments, MemberDisplayNames names, DisplayTime displayTime) {
        this.comments = comments;
        this.names = names;
        this.displayTime = displayTime;
    }

    @Transactional(readOnly = true)
    public ArticleComments of(Board board, Long articleId, Long viewerId, boolean moderator, BoardPermissions permissions) {
        var all = comments.findByArticle(board.getId(), articleId);
        var authors = names.authors(all.stream().map(ArticleComment::getAuthorId).toList());
        boolean hideDeleted = board.getDeletedCommentDisplay() == DeletedCommentDisplay.HIDE;
        var items = new ArrayList<CommentView>();
        var now = Instant.now();
        for (var comment : inDisplayOrder(all)) {
            if (!(comment.isDeleted() && hideDeleted)) {
                items.add(view(comment, authors, viewerId, moderator, permissions,
                        board.getNewMark().shows(comment.getCreatedAt(), now)));
            }
        }
        return new ArticleComments(List.copyOf(items), (int) all.stream().filter(comment -> !comment.isDeleted()).count());
    }

    /** Comments that are not deleted, per post; posts without any are left out. */
    @Transactional(readOnly = true)
    public Map<Long, Integer> counts(Collection<Article> posts) {
        var counts = new HashMap<Long, Integer>();
        if (!posts.isEmpty()) {
            var boardIds = posts.stream().map(post -> post.getBoard().getId()).collect(java.util.stream.Collectors.toSet());
            for (var row : comments.countLive(boardIds, posts.stream().map(Article::getId).toList())) {
                counts.put((Long) row[0], ((Number) row[1]).intValue());
            }
        }
        return counts;
    }

    /** Of these posts, those someone other than their author commented on (1:1 문의: answered). */
    @Transactional(readOnly = true)
    public java.util.Set<Long> answered(Long boardId, Collection<Long> articleIds) {
        return articleIds.isEmpty() ? java.util.Set.of()
                : java.util.Set.copyOf(comments.findAnswered(boardId, articleIds));
    }

    /** The ids of the member's comments under the post, deleted ones too. */
    @Transactional(readOnly = true)
    public List<Long> idsWrittenBy(Long boardId, Long articleId, Long authorId) {
        return comments.findIdsByAuthor(boardId, articleId, authorId);
    }

    /** The comment with this id under this post of the board; 404 when it is under another post or gone. */
    @Transactional(readOnly = true)
    public ArticleComment find(Long boardId, Long articleId, Long commentId) {
        return comments.findOne(boardId, articleId, commentId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."));
    }

    /** Each comment followed by its replies; both in the order they were written (ids ascending). */
    private static List<ArticleComment> inDisplayOrder(List<ArticleComment> oldestFirst) {
        var threads = new LinkedHashMap<Long, List<ArticleComment>>();
        for (var comment : oldestFirst) {
            var key = comment.getParentId() == null ? comment.getId() : comment.getParentId();
            threads.computeIfAbsent(key, k -> new ArrayList<>()).add(comment);
        }
        return threads.values().stream().flatMap(List::stream).toList();
    }

    private CommentView view(ArticleComment comment, Map<Long, MemberDisplayNames.Author> authors, Long viewerId, boolean moderator,
                             BoardPermissions permissions, boolean fresh) {
        boolean mine = viewerId != null && comment.isWrittenBy(viewerId);
        if (comment.isDeleted()) {
            return new CommentView(comment.getId(), false, true, null, null, null, false, false, null, false, false, false,
                    false, false, null);
        }
        boolean edited = comment.getUpdatedAt().isAfter(comment.getCreatedAt().plusSeconds(1));
        var author = MemberDisplayNames.Author.of(authors, comment.getAuthorId());
        boolean hidden = !SecretAccess.sees(comment, viewerId, moderator);
        return new CommentView(comment.getId(), comment.getParentId() != null, false, author.name(), author.level(), displayTime.formatShort(comment.getCreatedAt()),
                fresh, edited, hidden ? null : comment.getContent(), mine, !hidden && permissions.comment(),
                mine || permissions.manage(), comment.isSecret(), hidden, author.key());
    }
}
