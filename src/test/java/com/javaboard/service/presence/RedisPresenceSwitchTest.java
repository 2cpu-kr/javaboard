package com.javaboard.service.presence;

import com.javaboard.support.WebIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code javaboard.presence.store=redis} switches the current visitors to Redis, and pages keep working when Redis
 * cannot be reached (here nothing listens on the port): the visit is then just not counted.
 */
@TestPropertySource(properties = {"javaboard.presence.store=redis", "spring.data.redis.port=1",
        "spring.data.redis.timeout=500ms", "spring.data.redis.connect-timeout=500ms"})
class RedisPresenceSwitchTest extends WebIntegrationTest {

    @Autowired
    private PresenceStore store;

    @Test
    void theRedisStoreIsUsedAndAnUnreachableRedisDoesNotBreakPages() throws Exception {
        assertThat(store).isInstanceOf(RedisPresenceStore.class);
        var home = get(browser(), "/");
        assertThat(home.statusCode()).isEqualTo(200);
        assertThat(home.body()).contains("id=\"current-visitors\"");
    }
}
