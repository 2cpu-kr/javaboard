package com.javaboard.browser;

import com.javaboard.domain.member.User;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.domain.security.AdminUser;
import com.javaboard.domain.security.UserGroup;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.repository.security.AdminUserRepository;
import com.javaboard.repository.security.UserGroupRepository;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.support.WebIntegrationTest;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Drives the admin screens in headless Chromium against the test server, so the page scripts (dialogs, fetch calls
 * with the CSRF header, error lists, the shared notice) are exercised the way an administrator uses them.
 * Opt-in: needs the browser from {@code ./gradlew playwrightInstall} and {@code JAVABOARD_BROWSER_TESTS=true}.
 * Every test also fails on a script error or a Content-Security-Policy violation in the browser console.
 */
@Tag("browser")
@EnabledIfEnvironmentVariable(named = "JAVABOARD_BROWSER_TESTS", matches = "true")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AdminScreensBrowserTest extends WebIntegrationTest {

    private static final String PASSWORD = "Br0wser!pass";
    private static final String SUPER_ADMIN = "browser-super";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private UserGroupRepository groupRepository;

    @Autowired
    private SiteSettingRepository settingRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Playwright playwright;
    private Browser browser;
    private BrowserContext context;
    private Page page;
    private final List<String> consoleErrors = new ArrayList<>();

    @BeforeAll
    void startBrowser() {
        if (userRepository.findByUsername(SUPER_ADMIN).isEmpty()) {
            adminUserRepository.save(new AdminUser(
                    userRepository.save(new User(SUPER_ADMIN, passwordEncoder.encode(PASSWORD))), AdminRoles.SUPER_ADMIN));
        }
        if (groupCodes().noneMatch("BROWSER_BASE"::equals)) {
            groupRepository.save(new UserGroup("BROWSER_BASE", "브라우저기본", null));
        }
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
    }

    @AfterAll
    void stopBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void signIn() {
        consoleErrors.clear();
        context = browser.newContext(new Browser.NewContextOptions().setBaseURL("http://localhost:" + port).setLocale("ko-KR"));
        page = context.newPage();
        page.onConsoleMessage(message -> {
            // Chrome also logs the 400 answers these tests provoke on purpose (field errors); those are expected.
            if ("error".equals(message.type()) && !message.text().contains("status of 400")) {
                consoleErrors.add(message.text());
            }
        });
        page.onPageError(error -> consoleErrors.add(error));
        page.onDialog(dialog -> dialog.accept());

        page.navigate("/login");
        page.locator("#username").fill(SUPER_ADMIN);
        page.locator("#password").fill(PASSWORD);
        page.locator("button[type=submit]").click();
        page.waitForURL("**/admin/dashboard");
    }

    @AfterEach
    void closePage() {
        context.close();
        assertThat(consoleErrors).as("browser console errors (scripts or Content-Security-Policy)").isEmpty();
    }

    @Test
    void memberGroupsAreCreatedEditedAndDeletedThroughTheirDialogs() {
        page.navigate("/admin/member-groups");

        page.locator("#open-create").click();
        var create = page.locator("#create-dialog");
        assertThat(create).isVisible();
        create.locator("input[name=code]").fill("x");
        create.locator("input[name=name]").fill("잘못된코드");
        page.locator("#create-submit").click();
        // The server's field errors are listed in the dialog, which stays open.
        assertThat(page.locator("#create-errors")).isVisible();
        assertThat(page.locator("#create-errors")).containsText("코드:");

        create.locator("input[name=code]").fill("BROWSER_VIP");
        create.locator("input[name=name]").fill("브라우저VIP");
        page.locator("#create-submit").click();
        expectNotice("회원그룹 '브라우저VIP'을(를) 등록했습니다.");
        var row = groupRow("BROWSER_VIP");
        assertThat(row).containsText("브라우저VIP");

        row.locator(".edit-group").click();
        var edit = page.locator("#edit-dialog");
        assertThat(edit.locator("input[name=code]")).hasValue("BROWSER_VIP");
        edit.locator("input[name=name]").fill("브라우저VIP2");
        edit.locator("input[name=active]").uncheck();
        page.locator("#edit-submit").click();
        expectNotice("회원그룹 '브라우저VIP2'을(를) 수정했습니다.");
        assertThat(groupRow("BROWSER_VIP")).containsText("비활성");

        groupRow("BROWSER_VIP").locator(".delete-group").click();
        assertThat(page.locator("#delete-name")).hasText("브라우저VIP2");
        page.locator("#delete-confirm").click();
        expectNotice("회원그룹 '브라우저VIP2'을(를) 삭제했습니다.");
        assertThat(page.locator("tr.group-row:has(.group-code:text-is('BROWSER_VIP'))")).hasCount(0);
        assertThat(groupCodes()).doesNotContain("BROWSER_VIP");
    }

    @Test
    void aMemberGoesFromSignUpThroughBlockingAndDeletionToPurge() {
        page.navigate("/admin/members");

        page.locator("#open-create").click();
        var create = page.locator("#create-dialog");
        create.locator("input[name=username]").fill("browser-member");
        create.locator("input[name=nickname]").fill("브라우저회원");
        create.locator("input[name=email]").fill("browser-member@example.com");
        create.locator("input[name=password]").fill("password1");
        create.locator("input[name=groupCodes][value=BROWSER_BASE]").check();
        page.locator("#create-submit").click();
        assertThat(page.locator("#create-errors")).containsText("비밀번호:");

        create.locator("input[name=password]").fill(PASSWORD);
        page.locator("#create-submit").click();
        expectNotice("회원 'browser-member'을(를) 등록했습니다.");
        assertThat(memberRow("browser-member").locator(".member-group-badge")).hasText("브라우저기본");

        memberRow("browser-member").locator(".edit-groups").click();
        var groups = page.locator("#groups-dialog");
        assertThat(groups.locator("input[name=groupCodes][value=BROWSER_BASE]")).isChecked();
        groups.locator("input[name=groupCodes][value=BROWSER_BASE]").uncheck();
        page.locator("#groups-submit").click();
        expectNotice("회원 'browser-member'의 회원그룹을 변경했습니다.");
        assertThat(memberRow("browser-member").locator(".member-group-badge")).hasCount(0);

        // Blocking asks for confirmation (accepted by the dialog handler).
        memberRow("browser-member").locator(".toggle-status").click();
        expectNotice("회원 'browser-member'을(를) 차단했습니다.");
        assertThat(memberRow("browser-member").locator(".member-status-badge")).hasText("차단");

        memberRow("browser-member").locator(".delete-member").click();
        page.locator("#delete-confirm").click();
        expectNotice("회원 'browser-member'을(를) 삭제했습니다. 탈퇴 회원 메뉴에서 확인할 수 있습니다.");
        assertThat(page.locator("tr.member-row:has(.username:text-is('browser-member'))")).hasCount(0);

        page.navigate("/admin/withdrawn-members");
        page.locator("tr.member-row:has-text('browser-member') .purge-member").click();
        assertThat(page.locator("#purge-username")).hasText("browser-member");
        page.locator("#purge-confirm").click();
        expectNotice("탈퇴 회원 'browser-member'을(를) 완전 삭제했습니다.");
        assertThat(userRepository.findByUsername("browser-member")).isEmpty();
    }

    @Test
    void aSuperAdminAddsEditsAndDeletesAnAdministrator() {
        page.navigate("/admin/users");

        page.locator("#open-create").click();
        var create = page.locator("#create-dialog");
        create.locator("input[name=username]").fill("browser-admin");
        create.locator("input[name=email]").fill("browser-admin@example.com");
        create.locator("input[name=password]").fill(PASSWORD);
        page.locator("#create-submit").click();
        expectNotice("관리자 'browser-admin' 계정을 추가했습니다.");

        adminRow("browser-admin").locator(".edit-user").click();
        var edit = page.locator("#edit-dialog");
        assertThat(edit.locator("input[name=email]")).hasValue("browser-admin@example.com");
        edit.locator("input[name=email]").fill("browser-admin2@example.com");
        edit.locator("input[name=password]").fill("N3w!password");
        edit.locator("input[name=passwordConfirm]").fill("N3w!different");
        page.locator("#edit-submit").click();
        // Checked in the page before anything is sent.
        assertThat(page.locator("#edit-errors")).containsText("새 비밀번호와 확인 값이 일치하지 않습니다.");

        edit.locator("input[name=password]").fill("");
        edit.locator("input[name=passwordConfirm]").fill("");
        page.locator("#edit-submit").click();
        expectNotice("관리자 'browser-admin' 계정 정보를 수정했습니다.");
        assertThat(adminRow("browser-admin")).containsText("browser-admin2@example.com");

        adminRow("browser-admin").locator(".delete-user").click();
        page.locator("#delete-confirm").click();
        expectNotice("관리자 'browser-admin' 계정을 삭제했습니다.");
        assertThat(page.locator("tr.admin-user-row:has(.username:text-is('browser-admin'))")).hasCount(0);
    }

    @Test
    void aBooleanSettingIsAddedWithTheRadioButtonsAndListed() {
        try {
            page.navigate("/admin/settings");
            assertThat(page.locator("#list-status")).containsText("개의 설정이 있습니다.");

            page.locator("#new-setting").click();
            page.locator("#settingKey").fill("browser.flag");
            page.locator("#valueType").selectOption("BOOLEAN");
            // The text area gives way to true/false radios for BOOLEAN values.
            assertThat(page.locator("#text-value")).isHidden();
            page.locator("#boolean-value input[value=true]").check();
            page.locator("#save").click();

            expectNotice("설정 'browser.flag'을(를) 저장했습니다.");
            assertThat(page.locator("#settings tr:has-text('browser.flag')")).containsText("true");
            assertThat(settingRepository.findById("browser.flag")).hasValueSatisfying(setting -> {
                assertThat(setting.getSettingValue()).isEqualTo("true");
                assertThat(setting.getValueType()).isEqualTo("BOOLEAN");
            });
        } finally {
            // Other test classes in this context list every setting.
            settingRepository.deleteById("browser.flag");
        }
    }

    private java.util.stream.Stream<String> groupCodes() {
        return groupRepository.findAllByOrderByIdAsc().stream().map(UserGroup::getCode);
    }

    private void expectNotice(String message) {
        assertThat(page.locator("#admin-notice")).isVisible();
        assertThat(page.locator("#admin-notice-text")).hasText(message);
    }

    private Locator groupRow(String code) {
        return page.locator("tr.group-row:has(.group-code:text-is('" + code + "'))");
    }

    private Locator memberRow(String username) {
        return page.locator("tr.member-row:has(.username:text-is('" + username + "'))");
    }

    private Locator adminRow(String username) {
        return page.locator("tr.admin-user-row:has(.username:text-is('" + username + "'))");
    }
}
