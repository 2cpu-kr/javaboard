package com.javaboard.service.board;

import com.javaboard.dto.board.ArticleRow;
import com.javaboard.dto.board.BoardMenu;
import com.javaboard.service.board.ArticleQueryService.RecentArticle;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The home page's board content: the newest posts of every board the visitor may read, then each group with a
 * widget per board (its newest posts). Widgets are limited to the first {@value #WIDGETS} boards in menu order.
 */
@Service
public class BoardHomeService {

    static final int RECENT = 10;
    static final int WIDGETS = 12;
    static final int PER_WIDGET = 5;

    private final BoardAccess access;
    private final ArticleQueryService articles;

    public BoardHomeService(BoardAccess access, ArticleQueryService articles) {
        this.access = access;
        this.articles = articles;
    }

    /** One group of widgets on the home page. */
    public record GroupWidgets(String groupName, List<Widget> widgets) {
    }

    /** One board's newest posts. */
    public record Widget(BoardMenu.Item board, List<ArticleRow> articles) {
    }

    /** What the home page shows. */
    public record Home(List<RecentArticle> recent, List<GroupWidgets> groups) {
    }

    @Transactional(readOnly = true)
    public Home home(Authentication authentication) {
        var menu = access.menu(authentication);
        var boardIds = menu.stream().flatMap(group -> group.boards().stream()).map(BoardMenu.Item::id).toList();
        int[] left = {WIDGETS};
        var groups = menu.stream().map(group -> new GroupWidgets(group.groupName(), group.boards().stream()
                        .limit(Math.max(left[0], 0))
                        .peek(board -> left[0]--)
                        .map(board -> new Widget(board, articles.recent(List.of(board.id()), PER_WIDGET).stream()
                                .map(RecentArticle::article).toList()))
                        .toList()))
                .filter(group -> !group.widgets().isEmpty()).toList();
        return new Home(articles.recent(boardIds, RECENT), groups);
    }
}
