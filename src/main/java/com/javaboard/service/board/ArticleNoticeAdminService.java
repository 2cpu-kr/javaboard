package com.javaboard.service.board;

import com.javaboard.domain.audit.AuditAction;
import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.ArticleSearch;
import com.javaboard.dto.board.BoardNoticePage;
import com.javaboard.dto.board.BoardSummary;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.board.BoardRepository;
import com.javaboard.service.audit.AuditRecorder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Administrators' notices (게시판 관리 → 공지, menu {@value BoardAdminService#MENU}): a board's list as members see it,
 * inactive boards included, and marking a first post as a notice or no longer. Members with the board's MANAGE do
 * the same on the post ({@link ArticleService#markNotice}); administrators do not sign in to the site.
 */
@Service
public class ArticleNoticeAdminService {

    private final BoardRepository boards;
    private final ArticleQueryService query;
    private final AuditRecorder auditRecorder;

    public ArticleNoticeAdminService(BoardRepository boards, ArticleQueryService query, AuditRecorder auditRecorder) {
        this.boards = boards;
        this.query = query;
        this.auditRecorder = auditRecorder;
    }

    /** One page of the board's list: its notices, then its posts (all of them while searching). */
    @Transactional(readOnly = true)
    public BoardNoticePage page(Long boardId, int page, ArticleSearch search) {
        var board = find(boardId);
        return new BoardNoticePage(BoardSummary.of(board), query.list(board, page, search));
    }

    /** Marks a first post as a notice ({@code true}) or no longer; recorded as {@code BOARD_NOTICE_UPDATE}. */
    @Transactional
    public boolean mark(Long boardId, Long articleId, boolean notice) {
        var board = find(boardId);
        var article = query.find(board, articleId);
        if (!article.isFirstPost()) {
            throw new BusinessException(HttpStatus.CONFLICT, "답글은 공지로 정할 수 없습니다.");
        }
        article.markNotice(notice);
        auditRecorder.recordAdminAction(AuditAction.BOARD_NOTICE_UPDATE, String.valueOf(articleId),
                "board=" + board.getCode() + ", notice=" + notice);
        return article.isNotice();
    }

    private Board find(Long id) {
        return boards.findById(id).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "게시판을 찾을 수 없습니다."));
    }
}
