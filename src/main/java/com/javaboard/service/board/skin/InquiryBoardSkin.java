package com.javaboard.service.board.skin;

import com.javaboard.domain.board.Board;
import com.javaboard.dto.board.ArticleListView;
import com.javaboard.dto.board.ArticleRow;
import com.javaboard.dto.board.BoardPermissions;
import com.javaboard.service.board.CommentQueryService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 1:1 문의: number, title, asker, 답변 대기 / 답변 완료 and date. A question counts as answered once someone other
 * than its author commented on it (on such a board only administrators and board managers can). Picking it suggests
 * always-secret posts listed only to their authors, without votes, reports or scraps.
 */
@Component
@Order(30)
class InquiryBoardSkin implements BoardSkin {

    private final CommentQueryService comments;

    InquiryBoardSkin(CommentQueryService comments) {
        this.comments = comments;
    }

    @Override
    public String id() {
        return "inquiry";
    }

    @Override
    public String label() {
        return "1:1 문의";
    }

    @Override
    public String listFragment() {
        return "board/skins/inquiry :: list";
    }

    @Override
    public Map<String, Object> listExtras(Board board, ArticleListView list, BoardPermissions permissions) {
        return Map.of("answered", comments.answered(board.getId(), list.rows().stream().map(ArticleRow::id).toList()));
    }

    @Override
    public String suggestedSettings() {
        return "secretMode=ALWAYS listScope=OWN useRecommend=false useDisrecommend=false showVotesInList=false "
                + "useReport=false useScrap=false";
    }
}
