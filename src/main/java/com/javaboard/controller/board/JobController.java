package com.javaboard.controller.board;

import com.javaboard.controller.FormErrors;
import com.javaboard.controller.site.SitePage;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.board.BoardAccess;
import com.javaboard.service.board.jobs.JobPostings;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * A 구인 post's author or a board manager closes it ({@code POST /boards/<code>/<id>/close}, the 마감 button) and lands
 * back on it; a refusal shows next to the button ({@code jobError}).
 */
@SitePage
public class JobController {

    private final BoardAccess access;
    private final JobPostings jobs;

    public JobController(BoardAccess access, JobPostings jobs) {
        this.access = access;
        this.jobs = jobs;
    }

    @PostMapping("/boards/{code}/{id}/close")
    public String close(@PathVariable String code, @PathVariable Long id,
                        @AuthenticationPrincipal DatabaseUserPrincipal principal, Authentication authentication,
                        RedirectAttributes redirect) {
        var board = access.open(code);
        var permissions = access.permissions(authentication, board);
        BoardAccess.require(permissions.read(), "이 게시판의 글을 볼 권한이 없습니다.");
        try {
            jobs.close(board, id, principal.getUserId(), permissions.manage());
        } catch (BusinessException e) {
            if (!FormErrors.shownOnForm(e)) {
                throw e;
            }
            redirect.addFlashAttribute("jobError", e.getMessage());
        }
        return "redirect:/boards/" + board.getCode() + "/" + id;
    }
}
