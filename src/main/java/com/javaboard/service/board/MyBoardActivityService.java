package com.javaboard.service.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.ArticleComment;
import com.javaboard.dto.board.BoardMenu;
import com.javaboard.dto.common.PageNavigation;
import com.javaboard.dto.member.MyBoardActivity;
import com.javaboard.repository.board.ArticleCommentRepository;
import com.javaboard.repository.board.ArticleRepository;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * The member's own posts and comments (마이페이지 내 글·내 댓글), newest first, on the open boards they may read now
 * (like site search: a board they can no longer read is left out, and the post page checks the permission again).
 * Deleted comments are left out; deleted posts are gone with their comments.
 */
@Service
public class MyBoardActivityService {

    public static final int PAGE_SIZE = 20;

    private final BoardAccess boards;
    private final ArticleRepository articles;
    private final ArticleCommentRepository comments;
    private final CommentQueryService commentCounts;
    private final DisplayTime displayTime;

    public MyBoardActivityService(BoardAccess boards, ArticleRepository articles, ArticleCommentRepository comments,
                                  CommentQueryService commentCounts, DisplayTime displayTime) {
        this.boards = boards;
        this.articles = articles;
        this.comments = comments;
        this.commentCounts = commentCounts;
        this.displayTime = displayTime;
    }

    @Transactional(readOnly = true)
    public MyBoardActivity articles(Authentication authentication, Long userId, Long board, int page) {
        return list(authentication, board, page, ids -> articles.countByAuthor(userId, ids),
                (ids, pageable) -> articles.findByAuthor(userId, ids, pageable), this::articleRows);
    }

    @Transactional(readOnly = true)
    public MyBoardActivity comments(Authentication authentication, Long userId, Long board, int page) {
        return list(authentication, board, page, ids -> comments.countByAuthor(userId, ids),
                (ids, pageable) -> comments.findByAuthor(userId, ids, pageable), this::commentRows);
    }

    private <T> MyBoardActivity list(Authentication authentication, Long board, int page,
                                     Function<Collection<Long>, List<Object[]>> count,
                                     BiFunction<Collection<Long>, Pageable, List<T>> find,
                                     BiFunction<List<T>, Map<Long, BoardMenu.Item>, List<MyBoardActivity.Row>> rows) {
        var readable = new LinkedHashMap<Long, BoardMenu.Item>();
        boards.readable(authentication).forEach(group -> group.boards().forEach(item -> readable.put(item.id(), item)));
        if (readable.isEmpty()) {
            return MyBoardActivity.EMPTY;
        }
        var counts = new HashMap<Long, Long>();
        for (var row : count.apply(readable.keySet())) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        var tabs = readable.values().stream().filter(item -> counts.containsKey(item.id()))
                .map(item -> new MyBoardActivity.Tab(item.id(), item.name(), counts.get(item.id()))).toList();
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        var shown = board != null && counts.containsKey(board) ? board : null;
        long matching = shown == null ? total : counts.get(shown);
        int pages = (int) ((matching + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.clamp(page, 1, Math.max(pages, 1));
        var found = matching == 0 ? List.<T>of()
                : find.apply(shown == null ? readable.keySet() : Set.of(shown), PageRequest.of(current - 1, PAGE_SIZE));
        return new MyBoardActivity(new MyBoardActivity.Filter(shown), total, tabs, rows.apply(found, readable),
                PageNavigation.of(current, pages));
    }

    private List<MyBoardActivity.Row> articleRows(List<Article> found, Map<Long, BoardMenu.Item> readable) {
        var counts = commentCounts.counts(found.stream().map(Article::getId).toList());
        return found.stream().map(article -> {
            var item = readable.get(article.getBoard().getId());
            return new MyBoardActivity.Row(item.code(), item.name(), article.getId(), null, article.getTitle(), null,
                    displayTime.formatShort(article.getCreatedAt()), counts.getOrDefault(article.getId(), 0),
                    article.getViewCount());
        }).toList();
    }

    private List<MyBoardActivity.Row> commentRows(List<ArticleComment> found, Map<Long, BoardMenu.Item> readable) {
        return found.stream().map(comment -> {
            var article = comment.getArticle();
            var item = readable.get(article.getBoard().getId());
            return new MyBoardActivity.Row(item.code(), item.name(), article.getId(), comment.getId(), article.getTitle(),
                    comment.getContent(), displayTime.formatShort(comment.getCreatedAt()), 0, 0);
        }).toList();
    }
}
