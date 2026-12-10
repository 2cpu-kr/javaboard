package com.javaboard.controller.app;

import com.javaboard.domain.board.VoteType;
import com.javaboard.dto.app.AppDone;
import com.javaboard.dto.board.ArticleVotes;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.board.ArticleScrapService;
import com.javaboard.service.board.ArticleVoteService;
import com.javaboard.service.board.BoardAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * A post's recommend buttons and scrap in the app, under the web's rules ({@link ArticleVoteService},
 * {@link ArticleScrapService}): the board must use them, members only, no votes on one's own post, one vote each.
 */
@RestController
@RequestMapping(value = "/api/v1/boards/{code}/articles/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "App - Posts", description = "회원 앱: 추천, 스크랩, 편집기 이미지")
public class AppArticleActionController {

    private final BoardAccess access;
    private final ArticleVoteService votes;
    private final ArticleScrapService scraps;

    public AppArticleActionController(BoardAccess access, ArticleVoteService votes, ArticleScrapService scraps) {
        this.access = access;
        this.votes = votes;
        this.scraps = scraps;
    }

    /** {@code type}: {@code UP} (추천) or {@code DOWN} (비추천). */
    public record VoteRequest(VoteType type) {
    }

    @PostMapping(value = "/vote", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "추천·비추천", description = "type=UP(추천) 또는 DOWN(비추천). 같은 것을 다시 보내면 취소. 웹과 같은 규칙(내 글·이미 추천함은 409 등)")
    public AppDone<ArticleVotes> vote(@PathVariable String code, @PathVariable Long id, @RequestBody VoteRequest body,
                                      @AuthenticationPrincipal DatabaseUserPrincipal principal,
                                      Authentication authentication) {
        if (body == null || body.type() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "추천 종류(type)를 보내 주세요.");
        }
        var board = access.open(code);
        try {
            var message = votes.vote(board, id, principal.getUserId(), body.type(), access.permissions(authentication, board));
            return new AppDone<>(message, votes.panel(board, id, principal.getUserId()));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "이미 처리 중입니다. 잠시 후 다시 확인해 주세요.");
        }
    }

    @PutMapping("/scrap")
    @Operation(summary = "스크랩", description = "이미 스크랩했으면 그대로")
    public Map<String, Boolean> scrap(@PathVariable String code, @PathVariable Long id,
                                      @AuthenticationPrincipal DatabaseUserPrincipal principal,
                                      Authentication authentication) {
        var board = access.open(code);
        scraps.scrap(board, id, principal.getUserId(), access.permissions(authentication, board));
        return Map.of("scrapped", true);
    }

    @DeleteMapping("/scrap")
    @Operation(summary = "스크랩 취소")
    public Map<String, Boolean> unscrap(@PathVariable String code, @PathVariable Long id,
                                        @AuthenticationPrincipal DatabaseUserPrincipal principal) {
        access.open(code);
        scraps.unscrap(id, principal.getUserId());
        return Map.of("scrapped", false);
    }
}
