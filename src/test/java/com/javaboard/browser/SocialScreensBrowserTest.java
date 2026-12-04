package com.javaboard.browser;

import com.javaboard.support.BrowserTest;
import com.javaboard.support.BrowserTestSupport;
import com.javaboard.support.FakeSocialServer;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The SNS buttons in headless Chromium with the four providers configured ({@link FakeSocialServer}): their place and
 * size on the login page (phone), the sidebar card leading there without SNS buttons of its own (desktop), and a
 * whole Naver sign-up clicked through to the member's page. Screenshots go to build/browser-screenshots.
 */
@BrowserTest
class SocialScreensBrowserTest extends BrowserTestSupport {

    private static final FakeSocialServer PROVIDERS = FakeSocialServer.shared();

    @DynamicPropertySource
    static void providers(DynamicPropertyRegistry registry) {
        PROVIDERS.register(registry);
    }

    @Test
    void onAPhoneTheLoginPageShowsTheFourProvidersBelowTheFormInTouchSize() {
        openPage(new Browser.NewContextOptions().setViewportSize(360, 740).setIsMobile(true).setHasTouch(true));
        page.navigate("/login");
        screenshot("login-social-mobile");

        var buttons = page.locator(".social-login a.social-button");
        assertThat(buttons).hasCount(4);
        assertThat(page.locator(".social-login")).containsText("또는 SNS 계정으로 로그인");
        var form = page.locator("form[action='/login']").boundingBox();
        for (int i = 0; i < 4; i++) {
            var box = buttons.nth(i).boundingBox();
            assertThat(box.y).as("below the username form").isGreaterThan(form.y + form.height);
            assertThat(box.height).as("touch target").isGreaterThanOrEqualTo(44);
        }
        assertThat(buttons.nth(0)).hasCSS("background-color", "rgb(3, 199, 90)");
        assertThat(buttons.nth(1)).hasCSS("background-color", "rgb(254, 229, 0)");
        assertThat(buttons.nth(3)).hasCSS("background-color", "rgb(0, 0, 0)");
        assertThat((Boolean) page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")).isTrue();
    }

    @Test
    void onADesktopTheSidebarCardHasOnlyTheLoginButtonWhichLeadsToTheProviders() {
        openPage(new Browser.NewContextOptions().setViewportSize(1280, 800));
        page.navigate("/");
        screenshot("home-social-desktop");

        assertThat(page.locator("#login-card .social-button")).hasCount(0);
        var login = page.locator("#login-card a[href='/login']");
        assertThat(login).hasText("로그인");
        login.click();
        page.waitForURL("**/login");
        assertThat(page.locator(".social-login a.social-button")).hasCount(4);
    }

    @Test
    void aNaverSignUpClickedThroughAgreesAndEndsOnTheHomePageAndShowsTheLinkOnTheMembersPage() {
        PROVIDERS.nextUser("naver", new FakeSocialServer.User("naver-browser-1", "naver.browser@example.com", "브라우저회원"));
        openPage(new Browser.NewContextOptions().setViewportSize(360, 740).setIsMobile(true).setHasTouch(true));
        page.navigate("/login");
        page.locator(".social-login a[href='/oauth2/authorization/naver']").click();
        // The sign-up page shows what Naver shared and asks for the required agreements.
        page.waitForURL("**/register/social");
        assertThat(page.locator("#email")).hasValue("naver.browser@example.com");
        assertThat((Boolean) page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")).isTrue();
        screenshot("register-social-mobile");
        page.locator("#agreeAll").check();
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("가입하기")).click();
        page.waitForURL("**/");

        assertThat(page.locator("#profile-card")).containsText("브라우저회원");
        page.locator("#profile-card a[href='/my/profile']").click();
        page.waitForURL("**/my/profile");
        assertThat(page.locator("#username-section")).isVisible();
        assertThat(page.locator("#social-naver")).containsText("naver.browser@example.com");
        assertThat(page.locator("#social-naver button.social-unlink")).isVisible();
        assertThat(page.locator("#social-kakao button.social-link")).isVisible();
        assertThat((Boolean) page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")).isTrue();
        screenshot("my-social-mobile");
    }
}
