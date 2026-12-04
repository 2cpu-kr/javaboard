package com.javaboard.browser;

import com.javaboard.support.BrowserTest;
import com.javaboard.support.BrowserTestSupport;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The home page layout in headless Chromium: two columns with the sidebar on the right on a desktop, one column with
 * the login card first and a working hamburger menu on a small phone. Screenshots go to build/browser-screenshots.
 */
@BrowserTest
class HomeScreensBrowserTest extends BrowserTestSupport {

    private static final Path SCREENSHOTS = Path.of("build/browser-screenshots");

    @Test
    void onADesktopTheSidebarSitsRightOfTheContentAndTheMenuIsInline() {
        openPage(new Browser.NewContextOptions().setViewportSize(1280, 800));
        page.navigate("/");
        screenshot("home-desktop");

        var content = page.locator("#content").boundingBox();
        var sidebar = page.locator("#site-sidebar").boundingBox();
        assertThat(sidebar.x).as("sidebar right of the content").isGreaterThan(content.x + content.width - 1);
        assertThat(sidebar.width / (content.width + sidebar.width)).as("sidebar share").isBetween(0.2, 0.27);
        assertThat(page.locator("#menu-toggle")).isHidden();
        // Visitors sign in and sign up from the sidebar login card only, not from the header.
        assertThat(page.locator("#site-header a[href='/login'], #site-header a[href='/register']")).hasCount(0);
        assertThat(page.locator("#login-card a[href='/register']")).isVisible();
    }

    @Test
    void onAPhoneEverythingStacksWithTheLoginCardFirstAndTheMenuFolds() {
        openPage(new Browser.NewContextOptions().setViewportSize(360, 740).setIsMobile(true).setHasTouch(true));
        page.navigate("/");
        screenshot("home-mobile");

        var content = page.locator("#content").boundingBox();
        var sidebar = page.locator("#site-sidebar").boundingBox();
        assertThat(sidebar.y + sidebar.height).as("login card above the content").isLessThanOrEqualTo(content.y);
        assertThat((Boolean) page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")).isTrue();

        var menu = page.locator("#mobile-menu");
        assertThat(menu).isHidden();
        page.locator("#menu-toggle").click();
        assertThat(menu).isVisible();
        assertThat(page.locator("#menu-toggle")).hasAttribute("aria-expanded", "true");
        assertThat(menu.locator("a[href='/']")).isVisible();
        screenshot("home-mobile-menu");
        page.locator("#menu-toggle").click();
        assertThat(menu).isHidden();
        page.locator("#login-card a[href='/register']").click();
        page.waitForURL("**/register");
        assertThat(page.locator("h1")).hasText("회원가입");
    }

    private void screenshot(String name) {
        page.screenshot(new Page.ScreenshotOptions().setPath(SCREENSHOTS.resolve(name + ".png")).setFullPage(true));
    }
}
