package com.javaboard.service.board;

import com.javaboard.domain.board.Board;
import com.javaboard.domain.board.ListScope;
import com.javaboard.dto.board.ArticleRow;
import com.javaboard.dto.board.BoardMenu;
import com.javaboard.repository.board.BoardRepository;
import com.javaboard.service.board.ArticleQueryService.RecentArticle;
import com.javaboard.service.board.skin.LatestSkins;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The home page's board content: the newest posts of every board the visitor may list, then each group with a
 * widget per board drawn by the board's latest-post skin ({@link LatestSkins}). Widgets are limited to the first
 * {@value #WIDGETS} boards in menu order.
 */
@Service
public class BoardHomeService {

    static final int RECENT = 10;
    static final int WIDGETS = 12;

    private final BoardAccess access;
    private final ArticleQueryService articles;
    private final BoardRepository boards;
    private final LatestSkins skins;

    public BoardHomeService(BoardAccess access, ArticleQueryService articles, BoardRepository boards, LatestSkins skins) {
        this.access = access;
        this.articles = articles;
        this.boards = boards;
        this.skins = skins;
    }

    /** One group of widgets on the home page. */
    public record GroupWidgets(String groupName, List<Widget> widgets) {
    }

    /**
     * One board's newest posts with the fragment of its latest-post skin (always from code) and what that fragment
     * needs besides the posts.
     */
    public record Widget(BoardMenu.Item board, List<ArticleRow> articles, String fragment, Map<String, Object> extras) {
    }

    /** What the home page shows. */
    public record Home(List<RecentArticle> recent, List<GroupWidgets> groups) {
    }

    @Transactional(readOnly = true)
    public Home home(Authentication authentication) {
        var menu = access.menu(authentication);
        var boardIds = menu.stream().flatMap(group -> group.boards().stream()).map(BoardMenu.Item::id).toList();
        var shown = boardIds.subList(0, Math.min(WIDGETS, boardIds.size()));
        var entities = boards.findAllById(shown).stream().collect(Collectors.toMap(Board::getId, Function.identity()));
        var readable = readableIds(authentication);
        var groups = new ArrayList<GroupWidgets>();
        for (var group : menu) {
            // Boards that list only one's own posts (1:1 문의) have no widget: nothing of them is shared.
            var widgets = group.boards().stream().filter(board -> entities.containsKey(board.id()))
                    .filter(board -> entities.get(board.id()).getListScope() == ListScope.ALL)
                    .map(board -> widget(board, entities.get(board.id()), readable.contains(board.id()))).toList();
            if (!widgets.isEmpty()) {
                groups.add(new GroupWidgets(group.groupName(), widgets));
            }
        }
        return new Home(articles.recent(boardIds, RECENT), groups);
    }

    private Widget widget(BoardMenu.Item item, Board board, boolean canRead) {
        var skin = skins.of(board.getLatestSkin());
        var rows = articles.recent(List.of(item.id()), skin.posts()).stream().map(RecentArticle::article).toList();
        return new Widget(item, rows, skin.widgetFragment(), skin.widgetExtras(board, rows, canRead));
    }

    private Set<Long> readableIds(Authentication authentication) {
        return access.readable(authentication).stream().flatMap(group -> group.boards().stream())
                .map(BoardMenu.Item::id).collect(Collectors.toSet());
    }
}
