package com.javaboard.controller.board;

import com.javaboard.controller.site.SitePage;
import com.javaboard.dto.board.CommentForm;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.board.BoardAccess;
import com.javaboard.service.board.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Supplier;

/**
 * The comment forms under a post, for signed-in members only (SecurityConfig). Each goes back to the post: to the
 * saved comment, or to the form with what was typed and why it was refused (flash attributes {@code commentError},
 * {@code commentDraft}, {@code commentParent}, {@code commentEditing}).
 */
@SitePage
public class CommentController {

    private final BoardAccess access;
    private final CommentService service;

    public CommentController(BoardAccess access, CommentService service) {
        this.access = access;
        this.service = service;
    }

    @PostMapping("/boards/{code}/{id}/comments")
    public String write(@PathVariable String code, @PathVariable Long id, @Valid @ModelAttribute CommentForm form,
                        BindingResult result, @AuthenticationPrincipal DatabaseUserPrincipal principal,
                        Authentication authentication, RedirectAttributes flash) {
        var board = access.open(code);
        var permissions = access.permissions(authentication, board);
        BoardAccess.require(permissions.read(), "이 게시판의 글을 볼 권한이 없습니다.");
        return save(result, flash, code, id, form, null,
                () -> service.write(board, id, principal.getUserId(), form, permissions));
    }

    @PostMapping("/boards/{code}/{id}/comments/{commentId}/edit")
    public String edit(@PathVariable String code, @PathVariable Long id, @PathVariable Long commentId,
                       @Valid @ModelAttribute CommentForm form, BindingResult result,
                       @AuthenticationPrincipal DatabaseUserPrincipal principal, Authentication authentication,
                       RedirectAttributes flash) {
        var board = access.open(code);
        BoardAccess.require(access.permissions(authentication, board).read(), "이 게시판의 글을 볼 권한이 없습니다.");
        return save(result, flash, code, id, form, commentId, () -> {
            service.edit(board, id, commentId, principal.getUserId(), form);
            return commentId;
        });
    }

    @PostMapping("/boards/{code}/{id}/comments/{commentId}/delete")
    public String delete(@PathVariable String code, @PathVariable Long id, @PathVariable Long commentId,
                         @AuthenticationPrincipal DatabaseUserPrincipal principal, Authentication authentication) {
        var board = access.open(code);
        var permissions = access.permissions(authentication, board);
        BoardAccess.require(permissions.read(), "이 게시판의 글을 볼 권한이 없습니다.");
        service.delete(board, id, commentId, principal.getUserId(), permissions);
        return "redirect:" + postPath(code, id) + "#comments";
    }

    /** Saves and shows the comment, or goes back to the form that was sent with the reason. */
    private static String save(BindingResult result, RedirectAttributes flash, String code, Long articleId,
                               CommentForm form, Long editing, Supplier<Long> save) {
        String error;
        if (result.hasErrors()) {
            error = result.getAllErrors().getFirst().getDefaultMessage();
        } else {
            try {
                return "redirect:" + postPath(code, articleId) + "#comment-" + save.get();
            } catch (BusinessException e) {
                if (e.getStatus() != HttpStatus.CONFLICT) {
                    throw e;
                }
                error = e.getMessage();
            }
        }
        flash.addFlashAttribute("commentError", error);
        flash.addFlashAttribute("commentDraft", form.getContent());
        flash.addFlashAttribute("commentParent", form.getParentId());
        flash.addFlashAttribute("commentEditing", editing);
        var anchor = editing != null ? "comment-" + editing
                : form.getParentId() != null ? "comment-" + form.getParentId() : "comment-form";
        return "redirect:" + postPath(code, articleId) + "#" + anchor;
    }

    private static String postPath(String code, Long articleId) {
        return "/boards/" + code + "/" + articleId;
    }
}
