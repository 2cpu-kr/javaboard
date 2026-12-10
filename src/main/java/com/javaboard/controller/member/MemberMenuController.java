package com.javaboard.controller.member;

import com.javaboard.controller.site.SitePage;
import com.javaboard.service.member.MemberDisplayNames;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * The member menu's links ({@code fragments/member :: name}, opened by clicking a member's name): they point at a
 * member only by public id, never by username or numeric id, and lead to the pages that already take a nickname
 * (which the page shows anyway): writing them a message and their posts on a board. An unknown or withdrawn member is
 * not found.
 */
@SitePage
@RequestMapping("/members/{publicId}")
public class MemberMenuController {

    private final MemberDisplayNames names;

    public MemberMenuController(MemberDisplayNames names) {
        this.names = names;
    }

    /** Writing a message to the member (the message window asks to sign in first). */
    @GetMapping("/message")
    public String message(@PathVariable String publicId) {
        return "redirect:" + UriComponentsBuilder.fromPath("/messages/write")
                .queryParam("to", nickname(publicId)).build().encode().toUriString();
    }

    /** The member's posts on a board: its list searched by author. */
    @GetMapping("/posts")
    public String posts(@PathVariable String publicId, @RequestParam String board) {
        return "redirect:" + UriComponentsBuilder.fromPath("/boards/{code}").queryParam("field", "AUTHOR")
                .queryParam("q", nickname(publicId)).buildAndExpand(board).encode().toUriString();
    }

    private String nickname(String publicId) {
        return names.byPublicId(publicId).map(MemberDisplayNames.Named::nickname)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
