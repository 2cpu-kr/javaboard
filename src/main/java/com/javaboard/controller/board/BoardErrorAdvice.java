package com.javaboard.controller.board;

import com.javaboard.exception.BusinessException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Shows why a board page cannot be used (no permission, no such board or post, a post that cannot be deleted) on a
 * page of its own with the matching status, offering to sign in when a visitor was refused.
 */
@ControllerAdvice(assignableTypes = {BoardReadController.class, ArticleWriteController.class})
class BoardErrorAdvice {

    @ExceptionHandler(BusinessException.class)
    String refused(BusinessException error, Authentication authentication, HttpServletResponse response, Model model) {
        return show(error.getStatus().value(), error.getMessage(), authentication, response, model);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    String malformed(Authentication authentication, HttpServletResponse response, Model model) {
        return show(404, "글을 찾을 수 없습니다.", authentication, response, model);
    }

    private static String show(int status, String message, Authentication authentication, HttpServletResponse response,
                               Model model) {
        response.setStatus(status);
        model.addAttribute("message", message);
        model.addAttribute("offerSignIn", status == 403 && (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())));
        return "board/message";
    }
}
