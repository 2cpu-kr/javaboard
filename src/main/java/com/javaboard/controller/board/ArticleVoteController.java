package com.javaboard.controller.board;

import com.javaboard.controller.site.SitePage;
import com.javaboard.domain.board.VoteType;
import com.javaboard.dto.board.ArticleSearch;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.board.ArticleVoteService;
import com.javaboard.service.board.BoardAccess;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * The recommend (추천) and not-recommend (비추천) buttons of a post, for signed-in members only (SecurityConfig). Goes
 * back to the post's votes with what happened ({@code voteMessage}) or why it was refused ({@code voteError}),
 * keeping the list page and search the post was opened from.
 */
@SitePage
public class ArticleVoteController {

    private final BoardAccess access;
    private final ArticleVoteService votes;

    public ArticleVoteController(BoardAccess access, ArticleVoteService votes) {
        this.access = access;
        this.votes = votes;
    }

    @PostMapping("/boards/{code}/{id}/vote")
    public String vote(@PathVariable String code, @PathVariable Long id, @RequestParam VoteType type,
                       @RequestParam(defaultValue = "1") int page,
                       @RequestParam(required = false) ArticleSearch.Field field, @RequestParam(required = false) String q,
                       @AuthenticationPrincipal DatabaseUserPrincipal principal, Authentication authentication,
                       RedirectAttributes flash) {
        var board = access.open(code);
        var permissions = access.permissions(authentication, board);
        try {
            flash.addFlashAttribute("voteMessage", votes.vote(board, id, principal.getUserId(), type, permissions));
        } catch (BusinessException e) {
            if (e.getStatus() == HttpStatus.NOT_FOUND) {
                throw e;
            }
            flash.addFlashAttribute("voteError", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            // A double click raced its own first vote; the first one counted.
            flash.addFlashAttribute("voteError", "이미 처리 중입니다. 잠시 후 다시 확인해 주세요.");
        }
        return "redirect:" + BoardPages.postPath(code, id) + new ArticleSearch(field, q).link(page) + "#votes";
    }
}
