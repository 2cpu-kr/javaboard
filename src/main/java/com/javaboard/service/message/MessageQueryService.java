package com.javaboard.service.message;

import com.javaboard.domain.member.User;
import com.javaboard.domain.message.Message;
import com.javaboard.dto.common.PageNavigation;
import com.javaboard.dto.message.MessageBox;
import com.javaboard.dto.message.MessagePage;
import com.javaboard.dto.message.MessageRow;
import com.javaboard.dto.message.MessageView;
import com.javaboard.exception.BusinessException;
import com.javaboard.repository.message.MessageRepository;
import com.javaboard.service.member.MemberDisplayNames;
import com.javaboard.service.settings.DisplayTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Reading a member's messages: the boxes a page at a time, the unread count, and one message, which only its sender
 * and receiver may open (403 for anyone else). The receiver opening it marks it read.
 */
@Service
public class MessageQueryService {

    static final int PAGE_SIZE = 15;
    private static final String NOT_FOUND = "쪽지를 찾을 수 없습니다.";

    private final MessageRepository messages;
    private final MemberDisplayNames displayNames;
    private final MessageBlockService blocks;
    private final DisplayTime displayTime;

    public MessageQueryService(MessageRepository messages, MemberDisplayNames displayNames, MessageBlockService blocks,
                               DisplayTime displayTime) {
        this.messages = messages;
        this.displayNames = displayNames;
        this.blocks = blocks;
        this.displayTime = displayTime;
    }

    /** Page {@code page} (1-based; past the end shows the last page) of a box. */
    @Transactional(readOnly = true)
    public MessagePage page(Long userId, MessageBox box, int page) {
        int requested = Math.max(page, 1) - 1;
        var result = load(userId, box, requested);
        if (requested > 0 && requested >= result.getTotalPages() && result.getTotalPages() > 0) {
            result = load(userId, box, result.getTotalPages() - 1);
        }
        var counterparts = result.getContent().stream().map(message -> counterpart(message, box)).map(this::idOf).toList();
        var names = displayNames.of(counterparts);
        var rows = result.getContent().stream().map(message -> new MessageRow(message.getId(),
                MemberDisplayNames.nameOf(names, idOf(counterpart(message, box))), message.getTitle(),
                displayTime.formatShort(message.getCreatedAt()), displayTime.format(message.getReadAt()))).toList();
        return new MessagePage(box, rows, result.getTotalElements(),
                PageNavigation.of(result.getNumber() + 1, Math.max(result.getTotalPages(), 1)));
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return messages.countUnread(userId);
    }

    /**
     * Opens a message for {@code userId}: from the inbox when they received it, otherwise from the sent box. Marks it
     * read when the receiver opens it.
     */
    @Transactional
    public MessageView open(Long userId, Long messageId) {
        var message = messages.findById(messageId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, NOT_FOUND));
        boolean received = message.isReceivedBy(userId) && !message.isReceiverDeleted();
        boolean sent = message.isSentBy(userId) && !message.isSenderDeleted();
        if (!message.isReceivedBy(userId) && !message.isSentBy(userId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "이 쪽지를 볼 수 없습니다.");
        }
        if (!received && !sent) {
            throw new BusinessException(HttpStatus.NOT_FOUND, NOT_FOUND);
        }
        var box = received ? MessageBox.INBOX : MessageBox.SENT;
        if (received) {
            message.markRead(Instant.now());
        }
        var other = counterpart(message, box);
        Long otherId = idOf(other);
        String name = MemberDisplayNames.nameOf(displayNames.of(otherId == null ? List.of()
                : List.of(otherId)), otherId);
        String nickname = MemberDisplayNames.GONE.equals(name) ? null : name;
        return new MessageView(message.getId(), box, name, nickname, message.getTitle(), message.getContent(),
                displayTime.format(message.getCreatedAt()), displayTime.format(message.getReadAt()),
                otherId != null && blocks.hasBlocked(userId, otherId));
    }

    private Page<Message> load(Long userId, MessageBox box, int page) {
        var request = PageRequest.of(page, PAGE_SIZE);
        return box == MessageBox.INBOX ? messages.inbox(userId, request) : messages.sent(userId, request);
    }

    private static User counterpart(Message message, MessageBox box) {
        return box == MessageBox.INBOX ? message.getSender() : message.getReceiver();
    }

    private Long idOf(User user) {
        return user == null ? null : user.getId();
    }
}
