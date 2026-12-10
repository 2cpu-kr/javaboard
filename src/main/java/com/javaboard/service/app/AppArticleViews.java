package com.javaboard.service.app;

import com.javaboard.service.board.ArticleService;
import org.springframework.stereotype.Service;

import com.javaboard.service.common.RecentCache;

/**
 * Counts a post's view once per reader of the app, as the web counts once per session: the reader is the app
 * sign-in, or the address for visitors. Remembered in memory for the most recent readings only, so a restart or a
 * long time may count a reader again.
 */
@Service
public class AppArticleViews {

    private static final int REMEMBERED = 50_000;

    private final ArticleService articles;
    private final RecentCache<String, Boolean> seen = new RecentCache<>(REMEMBERED, RecentCache.FOREVER);

    public AppArticleViews(ArticleService articles) {
        this.articles = articles;
    }

    /** @param reader {@code session:<id>} or {@code address:<ip>} */
    public void count(String reader, Long articleId) {
        if (seen.putIfAbsent(reader + "/" + articleId, Boolean.TRUE)) {
            articles.countView(articleId);
        }
    }
}
