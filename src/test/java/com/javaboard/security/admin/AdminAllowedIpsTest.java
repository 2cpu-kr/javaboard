package com.javaboard.security.admin;

import com.javaboard.support.WebIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/** A client outside {@code JAVABOARD_ADMIN_ALLOWED_IPS} (tests come from 127.0.0.1) finds no admin area at all. */
@TestPropertySource(properties = "javaboard.security.admin.allowed-ips=203.0.113.0/24")
class AdminAllowedIpsTest extends WebIntegrationTest {

    @Test
    void otherAddressesGetNotFoundOnlyInTheAdminArea() throws Exception {
        try (var browser = browser()) {
            for (var path : new String[]{"/admin/login", "/admin/dashboard", "/api/admin/settings", "/%61dmin/login"}) {
                assertThat(get(browser, path).statusCode()).as(path).isEqualTo(404);
            }
            assertThat(get(browser, "/").statusCode()).isEqualTo(200);
            assertThat(get(browser, "/login").statusCode()).isEqualTo(200);
        }
    }
}
