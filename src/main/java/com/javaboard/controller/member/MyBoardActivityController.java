package com.javaboard.controller.member;

import com.javaboard.controller.site.SitePage;
import com.javaboard.dto.member.MyBoardActivity;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.board.MyBoardActivityService;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The member's own posts ({@code /my/articles}) and comments ({@code /my/comments}), members only like the rest of
 * {@code /my/**}; {@code templates/my/activity.html}, filtered by {@code board}.
 */
@SitePage
public class MyBoardActivityController {

    private final MyBoardActivityService activity;

    public MyBoardActivityController(MyBoardActivityService activity) {
        this.activity = activity;
    }

    @GetMapping("/my/articles")
    public String articles(@RequestParam(required = false) Long board, @RequestParam(defaultValue = "1") int page,
                           Authentication authentication, Model model) {
        return show(model, "articles", activity.articles(authentication, userId(authentication), board, page));
    }

    @GetMapping("/my/comments")
    public String comments(@RequestParam(required = false) Long board, @RequestParam(defaultValue = "1") int page,
                           Authentication authentication, Model model) {
        return show(model, "comments", activity.comments(authentication, userId(authentication), board, page));
    }

    private static Long userId(Authentication authentication) {
        return ((DatabaseUserPrincipal) authentication.getPrincipal()).getUserId();
    }

    private static String show(Model model, String kind, MyBoardActivity view) {
        model.addAttribute("kind", kind);
        model.addAttribute("activity", view);
        return "my/activity";
    }
}
