package com.javaboard.service.message;

import com.javaboard.repository.message.MessageRepository;
import com.javaboard.service.member.unread.UnreadKind;
import com.javaboard.service.member.unread.UnreadSource;
import org.springframework.stereotype.Component;

/** Counts a member's unread messages for real (still in their inbox, never opened), to set the kept count again. */
@Component
class MessageUnreadSource implements UnreadSource {

    private final MessageRepository messages;

    MessageUnreadSource(MessageRepository messages) {
        this.messages = messages;
    }

    @Override
    public UnreadKind kind() {
        return UnreadKind.MESSAGE;
    }

    @Override
    public long count(Long userId) {
        return messages.countUnread(userId);
    }
}
