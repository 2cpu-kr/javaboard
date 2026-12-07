package com.javaboard.controller.member;

import com.javaboard.controller.board.BoardWebTest;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.domain.security.AdminRole;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.repository.security.AdminUserRepository;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Username and password recovery by mail (a recording mail sender instead of SMTP): the pages answer the same for
 * members and strangers, mails go only to active members' own addresses at most once a minute, and a reset link sets
 * a new password once, within its hour, ending the member's other sessions. Usernames start with "rcv-".
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestPropertySource(properties = {"spring.mail.host=localhost", "javaboard.mail.from=Javaboard <no-reply@example.test>",
        "javaboard.site-url=https://board.example.test/", "javaboard.mail.async=false"})
@Import(AccountRecoveryTest.RecordingMail.class)
class AccountRecoveryTest extends BoardWebTest {

    private static final String NEW_PASSWORD = "Reset!pass2";

    @TestConfiguration
    static class RecordingMail {
        static final List<SimpleMailMessage> SENT = new CopyOnWriteArrayList<>();

        @Bean
        JavaMailSenderImpl javaMailSender() {
            return new JavaMailSenderImpl() {
                @Override
                protected void doSend(MimeMessage[] mimeMessages, Object[] originalMessages) {
                    for (var message : originalMessages) {
                        SENT.add((SimpleMailMessage) message);
                    }
                }
            };
        }
    }

    @Autowired
    private AdminUserRepository adminUserRepository;

    @BeforeAll
    void seed() {
        transactionTemplate.executeWithoutResult(status -> {
            for (var name : List.of("rcv-member", "rcv-reset", "rcv-blocked")) {
                var profile = new UserProfile(userRepository.save(new User(name, passwordEncoder.encode(PASSWORD))), name + "닉");
                profile.setEmail(name + "@example.test");
                entityManager.persist(profile);
            }
            var admin = userRepository.save(new User("rcv-admin", passwordEncoder.encode(PASSWORD)));
            var profile = new UserProfile(admin, "rcv관리자");
            profile.setEmail("rcv-admin@example.test");
            entityManager.persist(profile);
            adminUserRepository.save(new AdminUser(admin, AdminRole.ADMIN));
        });
        jdbcTemplate.update("UPDATE users SET status = 'BLOCKED' WHERE username = 'rcv-blocked'");
    }

    @BeforeEach
    void clearMail() {
        RecordingMail.SENT.clear();
    }

    private String findId(String email) throws Exception {
        return location(submitForm(browser(), "/find-id", "/find-id", Map.of("email", email)));
    }

    private String findPassword(String username, String email) throws Exception {
        return location(submitForm(browser(), "/find-password", "/find-password", Map.of("username", username, "email", email)));
    }

    /** Lets the next mail of the account go out at once (one per minute otherwise). */
    private void waitOver(String username) {
        jdbcTemplate.update("UPDATE email_verifications SET created_at = DATEADD('MINUTE', -2, created_at) "
                + "WHERE user_id = (SELECT id FROM users WHERE username = ?)", username);
    }

    private static String resetPath(SimpleMailMessage mail) {
        var link = mail.getText().lines().filter(line -> line.startsWith("https://")).findFirst().orElseThrow();
        assertThat(link).startsWith("https://board.example.test/reset-password?token=");
        var uri = URI.create(link);
        return uri.getPath() + "?" + uri.getRawQuery();
    }

    private static String token(String resetPath) {
        return resetPath.substring(resetPath.indexOf("token=") + "token=".length());
    }

    @Test
    void theUsernameGoesOnlyToAnActiveMembersOwnEmail() throws Exception {
        assertThat(page(browser(), "/")).contains("href=\"/find-id\"").doesNotContain("(준비 중)");
        assertThat(page(browser(), "/login")).contains("href=\"/find-id\"");
        assertThat(findId("RCV-member@Example.test ")).isEqualTo("/find-id?sent");
        assertThat(RecordingMail.SENT).singleElement().satisfies(mail -> {
            assertThat(mail.getTo()).containsExactly("rcv-member@example.test");
            assertThat(mail.getFrom()).isEqualTo("Javaboard <no-reply@example.test>");
            assertThat(mail.getText()).contains("아이디: rcv-member", "https://board.example.test/login");
        });
        assertThat(findId("rcv-member@example.test")).as("once a minute").isEqualTo("/find-id?sent");
        for (var email : List.of("nobody@example.test", "rcv-admin@example.test", "rcv-blocked@example.test")) {
            assertThat(findId(email)).as(email).isEqualTo("/find-id?sent");
        }
        assertThat(RecordingMail.SENT).hasSize(1);
        assertThat(page(browser(), "/find-id?sent")).contains("recovery-sent");
        assertThat(submitForm(browser(), "/find-id", "/find-id", Map.of("email", "not-an-email")).body())
                .contains("올바른 이메일");
    }

    @Test
    void aResetLinkSetsANewPasswordOnceAndEndsOtherSessions() throws Exception {
        assertThat(findPassword("rcv-reset", "rcv-member@example.test")).isEqualTo("/find-password?sent");
        assertThat(findPassword("rcv-admin", "rcv-admin@example.test")).isEqualTo("/find-password?sent");
        assertThat(RecordingMail.SENT).as("username and email of different accounts, an administrator").isEmpty();

        var signedIn = member("rcv-reset");
        assertThat(get(signedIn, "/my/profile").statusCode()).isEqualTo(200);
        assertThat(findPassword("rcv-reset", "rcv-reset@example.test")).isEqualTo("/find-password?sent");
        var path = resetPath(RecordingMail.SENT.getFirst());
        var visitor = browser();
        var form = get(visitor, path);
        assertThat(form.headers().firstValue("Referrer-Policy")).hasValue("no-referrer");
        assertThat(form.body()).contains("name=\"token\"", "name=\"passwordConfirm\"").doesNotContain("reset-invalid");

        var fields = new java.util.HashMap<String, Object>(Map.of("token", token(path), "password", NEW_PASSWORD,
                "passwordConfirm", "Other!pass3"));
        assertThat(submitForm(visitor, path, "/reset-password", fields).body()).contains("name=\"passwordConfirm\"")
                .doesNotContain("reset-invalid");
        fields.put("passwordConfirm", NEW_PASSWORD);
        assertThat(location(submitForm(visitor, path, "/reset-password", fields))).isEqualTo("/login?reset");
        assertThat(lastAudit("MEMBER_PASSWORD_RESET")).isNotNull();

        assertThat(get(signedIn, "/my/profile").statusCode()).as("the other session ended").isEqualTo(302);
        assertThat(loginRedirect(browser(), "rcv-reset", PASSWORD)).contains("error");
        assertThat(loginRedirect(browser(), "rcv-reset", NEW_PASSWORD)).isEqualTo("/");
        assertThat(page(visitor, path)).as("used once").contains("reset-invalid").doesNotContain("name=\"passwordConfirm\"");
    }

    @Test
    void onlyTheNewestUnexpiredLinkWorks() throws Exception {
        assertThat(findPassword("rcv-member", "rcv-member@example.test")).isEqualTo("/find-password?sent");
        var first = resetPath(RecordingMail.SENT.getFirst());
        assertThat(findPassword("rcv-member", "rcv-member@example.test")).isEqualTo("/find-password?sent");
        assertThat(RecordingMail.SENT).as("once a minute").hasSize(1);
        waitOver("rcv-member");
        assertThat(findPassword("rcv-member", "rcv-member@example.test")).isEqualTo("/find-password?sent");
        var second = resetPath(RecordingMail.SENT.get(1));
        assertThat(page(browser(), first)).contains("reset-invalid");
        assertThat(page(browser(), second)).doesNotContain("reset-invalid");
        jdbcTemplate.update("UPDATE email_verifications SET expires_at = DATEADD('HOUR', -2, expires_at) WHERE purpose = 'PASSWORD_RESET'");
        assertThat(page(browser(), second)).as("expired").contains("reset-invalid");
        assertThat(page(browser(), "/reset-password?token=made-up")).contains("reset-invalid");
    }
}
