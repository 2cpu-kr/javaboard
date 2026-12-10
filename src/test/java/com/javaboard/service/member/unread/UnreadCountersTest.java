package com.javaboard.service.member.unread;

import com.javaboard.controller.board.BoardWebTest;
import com.javaboard.domain.notification.NotificationType;
import com.javaboard.dto.message.MessageForm;
import com.javaboard.service.member.LastLoginService;
import com.javaboard.service.message.MessageQueryService;
import com.javaboard.service.message.MessageService;
import com.javaboard.service.notification.NotificationRetention;
import com.javaboard.service.notification.NotificationService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unread counts kept on the account: raised when a message or notification arrives, lowered when it is read or
 * removed, never below 0; the pages show the kept numbers, opening a list or signing in after the sync period sets
 * them again from real counts, and old notifications are removed with their unread ones taken off. Usernames start
 * with "unr-".
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UnreadCountersTest extends BoardWebTest {

    @Autowired
    private MessageService messages;
    @Autowired
    private MessageQueryService messageQueries;
    @Autowired
    private NotificationService notifications;
    @Autowired
    private NotificationRetention retention;
    @Autowired
    private LastLoginService lastLogins;

    @BeforeAll
    void seed() {
        members(Map.of("unr-sender", "안읽음보낸이", "unr-receiver", "안읽음받는이", "unr-other", "안읽음다른이"));
    }

    private long id(String username) {
        return userRepository.findByUsername(username).orElseThrow().getId();
    }

    private int kept(String column, String username) {
        return jdbcTemplate.queryForObject("SELECT " + column + " FROM users WHERE username = ?", Integer.class, username);
    }

    private long send(String to) {
        var form = new MessageForm(List.of(to), "제목");
        form.setContent("내용");
        messages.send(id("unr-sender"), form);
        return jdbcTemplate.queryForObject("SELECT MAX(id) FROM messages", Long.class);
    }

    @Test
    void messagesRaiseAndLowerTheCountWithoutCounting() throws Exception {
        long first = send("안읽음받는이");
        long second = send("안읽음받는이");
        assertThat(kept("unread_messages", "unr-receiver")).isEqualTo(2);
        assertThat(kept("unread_notifications", "unr-receiver")).as("a message notification each").isEqualTo(2);

        transactionTemplate.executeWithoutResult(status -> messageQueries.open(id("unr-receiver"), first));
        assertThat(kept("unread_messages", "unr-receiver")).isEqualTo(1);
        assertThat(kept("unread_notifications", "unr-receiver")).as("its notification read too").isEqualTo(1);
        transactionTemplate.executeWithoutResult(status -> messageQueries.open(id("unr-receiver"), first));
        assertThat(kept("unread_messages", "unr-receiver")).as("opening it again changes nothing").isEqualTo(1);

        messages.remove(id("unr-receiver"), List.of(first, second));
        assertThat(kept("unread_messages", "unr-receiver")).as("the unread one removed").isZero();
        messages.remove(id("unr-sender"), List.of(first, second));
        assertThat(kept("unread_messages", "unr-sender")).isZero();

        send("안읽음받는이");
        var receiver = member("unr-receiver");
        jdbcTemplate.update("UPDATE users SET unread_messages = 7 WHERE username = ?", "unr-receiver");
        assertThat(page(receiver, "/")).as("pages show the kept number").contains("data-unread-badge", ">7<");
        page(receiver, "/messages/inbox");
        assertThat(kept("unread_messages", "unr-receiver")).as("opening the box counts again").isEqualTo(1);
    }

    @Test
    void notificationsRaiseAndLowerTheCountAndOldOnesAreRemoved() {
        long other = id("unr-other");
        notifications.notify(other, NotificationType.COMMENT, id("unr-sender"), 1L, "/", "하나");
        notifications.notify(other, NotificationType.COMMENT, id("unr-sender"), 2L, "/", "둘");
        notifications.notify(other, NotificationType.COMMENT, other, 3L, "/", "자기 자신");
        assertThat(kept("unread_notifications", "unr-other")).isEqualTo(2);

        long firstId = jdbcTemplate.queryForObject("SELECT MIN(id) FROM notifications WHERE user_id = ?", Long.class, other);
        notifications.open(other, firstId);
        notifications.open(other, firstId);
        assertThat(kept("unread_notifications", "unr-other")).isEqualTo(1);
        notifications.markAllRead(other);
        assertThat(kept("unread_notifications", "unr-other")).isZero();

        notifications.notify(other, NotificationType.COMMENT, id("unr-sender"), 4L, "/", "셋");
        notifications.notify(other, NotificationType.COMMENT, id("unr-sender"), 5L, "/", "넷");
        jdbcTemplate.update("UPDATE notifications SET created_at = ? WHERE user_id = ? AND target_id = 4",
                java.sql.Timestamp.valueOf(java.time.LocalDateTime.of(2000, 1, 1, 0, 0)), other);
        assertThat(retention.removeOld()).isPositive();
        assertThat(kept("unread_notifications", "unr-other")).as("the old unread one taken off").isEqualTo(1);

        notifications.deleteAll(other);
        assertThat(kept("unread_notifications", "unr-other")).isZero();
    }

    @Test
    void signingInCountsAgainOnlyAfterTheSyncPeriod() {
        long other = id("unr-other");
        jdbcTemplate.update("UPDATE users SET unread_messages = 5, unread_synced_at = ? WHERE id = ?",
                java.sql.Timestamp.from(java.time.Instant.now()), other);
        lastLogins.record(other, "127.0.0.1");
        assertThat(kept("unread_messages", "unr-other")).as("counted recently: left as kept").isEqualTo(5);

        jdbcTemplate.update("UPDATE users SET unread_synced_at = ? WHERE id = ?",
                java.sql.Timestamp.valueOf(java.time.LocalDateTime.of(2000, 1, 1, 0, 0)), other);
        lastLogins.record(other, "127.0.0.1");
        assertThat(kept("unread_messages", "unr-other")).as("counted again").isZero();

        jdbcTemplate.update("UPDATE users SET unread_messages = 3, unread_synced_at = NULL WHERE id = ?", other);
        assertThat(messageQueries.unreadCount(other)).as("never counted: counted on first read").isZero();
    }
}
