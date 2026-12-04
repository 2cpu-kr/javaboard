package com.javaboard.browser;

import com.javaboard.support.BrowserTest;
import com.javaboard.support.BrowserTestSupport;
import com.javaboard.support.FakeSocialServer;
import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The SNS buttons in headless Chromium with the four providers configured ({@link FakeSocialServer}): their place and
 * size on the login page (phone) and in the sidebar card (desktop), and a whole Naver sign-up clicked through to the
 * member's page. Screenshots go to build/browser-screenshots.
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
    void onADesktopTheSidebarCardShowsTheProvidersTwoPerRow() {
        openPage(new Browser.NewContextOptions().setViewportSize(1280, 800));
        page.navigate("/");
        screenshot("home-social-desktop");

        var buttons = page.locator("#login-card .social-login a.social-button");
        assertThat(buttons).hasCount(4);
        var first = buttons.nth(0).boundingBox();
        var second = buttons.nth(1).boundingBox();
        var third = buttons.nth(2).boundingBox();
        assertThat(second.y).as("two per row").isEqualTo(first.y);
        assertThat(third.y).isGreaterThan(first.y);
        var card = page.locator("#login-card").boundingBox();
        assertThat(second.x + second.width).as("inside the card").isLessThanOrEqualTo(card.x + card.width);
    }

    @Test
    void aNaverSignUpClickedThroughEndsOnTheHomePageAndShowsTheLinkOnTheMembersPage() {
        PROVIDERS.nextUser("naver", new FakeSocialServer.User("naver-browser-1", "naver.browser@example.com", "브라우저회원"));
        openPage(new Browser.NewContextOptions().setViewportSize(360, 740).setIsMobile(true).setHasTouch(true));
        page.navigate("/login");
        page.locator(".social-login a[href='/oauth2/authorization/naver']").click();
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
