package com.javaboard.service.app.push;

import com.javaboard.support.FakeFcmServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Firebase Cloud Messaging HTTP v1 against a stand-in: a signed JWT for the access token, then the message. */
class FcmPushSenderTest {

    private final FakeFcmServer fcm = new FakeFcmServer();

    @AfterEach
    void stop() {
        fcm.stop();
    }

    @Test
    void sendsWithAnAccessTokenFromASignedJwtAndKeepsTheToken() throws Exception {
        var sender = new FcmPushSender(fcm.credentials(), fcm.baseUrl(), Clock.systemUTC());
        assertThat(sender.send("device-1", "댓글", "누가 댓글을 달았습니다", Map.of("kind", "ARTICLE", "articleId", "7")))
                .isEqualTo(AppPushSender.Result.SENT);
        assertThat(sender.send("device-2", "답글", "또", Map.of())).isEqualTo(AppPushSender.Result.SENT);

        assertThat(fcm.assertions).as("one access token for both").hasSize(1);
        assertThat(fcm.messages).hasSize(2);
        var first = fcm.messages.getFirst();
        assertThat(first.path("token").asString()).isEqualTo("device-1");
        assertThat(first.path("notification").path("title").asString()).isEqualTo("댓글");
        assertThat(first.path("data").path("articleId").asString()).isEqualTo("7");
    }

    @Test
    void aTokenFirebaseNoLongerKnowsIsGone() throws Exception {
        fcm.gone.add("old-device");
        var sender = new FcmPushSender(fcm.credentials(), fcm.baseUrl(), Clock.systemUTC());
        assertThat(sender.send("old-device", "t", "x", Map.of())).isEqualTo(AppPushSender.Result.GONE);
    }
}
