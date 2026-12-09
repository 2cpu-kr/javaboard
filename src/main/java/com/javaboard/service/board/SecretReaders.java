package com.javaboard.service.board;

import com.javaboard.domain.board.Article;
import com.javaboard.domain.board.Board;
import com.javaboard.exception.BusinessException;
import com.javaboard.service.board.skin.BoardSkins;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Who opens a secret post: those of {@link SecretAccess} (its author, administrators, the board's managers) and
 * whoever the board's skin also shows it to ({@code BoardSkin.showsSecretTo}, e.g. a closed trade's commenters).
 */
@Component
public class SecretReaders {

    private final BoardSkins skins;

    public SecretReaders(BoardSkins skins) {
        this.skins = skins;
    }

    public boolean sees(Board board, Article article, Long viewerId, boolean moderator) {
        return SecretAccess.sees(article, viewerId, moderator)
                || viewerId != null && skins.of(board.getSkin()).showsSecretTo(article, viewerId);
    }

    /** Refuses (403) a secret post the viewer may not see. */
    public void require(Board board, Article article, Long viewerId, boolean moderator) {
        if (!sees(board, article, viewerId, moderator)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, SecretAccess.REFUSED);
        }
    }
}
