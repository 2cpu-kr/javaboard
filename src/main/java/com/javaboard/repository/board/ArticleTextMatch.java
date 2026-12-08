package com.javaboard.repository.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.ArticleComment;
import com.javaboard.domain.board.ListScope;
import com.javaboard.dto.board.ArticleSearch;
import com.javaboard.dto.common.SearchWords;
import com.javaboard.repository.common.TextMatch;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

/**
 * Where a post search looks (board search and site search): title, content and the post's comments that are not
 * deleted. Author searches are by nickname and handled by the caller. Secret posts and comments count only for their
 * author and moderators ({@code viewerId} null for a visitor or an administrator account, {@code moderator} true for
 * administrators and board managers).
 */
public final class ArticleTextMatch {

    private ArticleTextMatch() {
    }

    /** A comment of the post (same board, so PostgreSQL reads only that board's partition) that has the word. */
    public static TextMatch.Place<Article> comments(Long viewerId, boolean moderator) {
        return (root, query, cb, pattern) -> {
            var sub = query.subquery(Integer.class);
            var comment = sub.from(ArticleComment.class);
            sub.select(cb.literal(1)).where(cb.equal(comment.get("article"), root),
                    cb.equal(comment.get("boardId"), root.get("board").get("id")),
                    cb.isFalse(comment.get("deleted")), visible(cb, comment, viewerId, moderator),
                    cb.like(cb.lower(comment.get("content")), pattern, '\\'));
            return cb.exists(sub);
        };
    }

    /** Every word in the field's places; {@link ArticleSearch.Field#AUTHOR} is not a text match. */
    public static Specification<Article> of(ArticleSearch.Field field, SearchWords words, Long viewerId, boolean moderator) {
        List<TextMatch.Place<Article>> places = switch (field) {
            case ALL -> List.of(TextMatch.attribute("title"), TextMatch.attribute("content"), comments(viewerId, moderator));
            case TITLE_CONTENT -> List.of(TextMatch.attribute("title"), TextMatch.attribute("content"));
            case TITLE -> List.of(TextMatch.attribute("title"));
            case CONTENT -> List.of(TextMatch.attribute("content"));
            case COMMENT -> List.of(comments(viewerId, moderator));
            case AUTHOR -> throw new IllegalArgumentException("Author searches look up the nickname");
        };
        return TextMatch.everyWord(words, places);
    }

    /**
     * Posts the viewer may see: not secret and not on a board that lists only one's own posts, or their own, or
     * every post for a moderator.
     */
    public static Specification<Article> visibleTo(Long viewerId, boolean moderator) {
        return (root, query, cb) -> {
            if (moderator) {
                return cb.conjunction();
            }
            var shared = cb.equal(root.get("board").get("listScope"), ListScope.ALL);
            Predicate open = cb.and(cb.isFalse(root.get("secret")), shared);
            return viewerId == null ? open : cb.or(open, cb.equal(root.get("author").get("id"), viewerId));
        };
    }

    private static Predicate visible(CriteriaBuilder cb, Path<?> item, Long viewerId, boolean moderator) {
        if (moderator) {
            return cb.conjunction();
        }
        Predicate open = cb.isFalse(item.get("secret"));
        return viewerId == null ? open : cb.or(open, cb.equal(item.get("author").get("id"), viewerId));
    }
}
