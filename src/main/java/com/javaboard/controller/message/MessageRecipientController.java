package com.javaboard.controller.message;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.service.message.MessageService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Checks one exact nickname for the message form before it is added as a receiver. The answer is only "may receive"
 * or not: an unknown nickname, a withdrawn member and a block all look the same, and nothing else is listed.
 */
@Hidden
@RestController
public class MessageRecipientController {

    private final MessageService messages;

    public MessageRecipientController(MessageService messages) {
        this.messages = messages;
    }

    @GetMapping("/messages/recipients/check")
    public Map<String, Object> check(@AuthenticationPrincipal DatabaseUserPrincipal principal,
                                     @RequestParam String nickname) {
        var name = AccountRules.normalizeNickname(nickname);
        boolean available = !name.isEmpty() && messages.canSendTo(principal.getUserId(), name);
        return Map.of("nickname", name, "available", available);
    }
}
