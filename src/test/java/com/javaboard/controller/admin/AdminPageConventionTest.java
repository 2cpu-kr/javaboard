package com.javaboard.controller.admin;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RestController;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.Map;

import static com.javaboard.support.TestHtml.unversioned;
import static org.assertj.core.api.Assertions.assertThat;

/** What every admin page shares: the {@link AdminPage} marker, the layout's scripts and the CSRF cookie. */
class AdminPageConventionTest extends AdminWebTestSupport {

    @Autowired
    private ApplicationContext context;

    @Test
    void everyPageControllerIsAnAdminPage() {
        var pages = context.getBeansWithAnnotation(Controller.class).values().stream()
                .map(bean -> ClassUtils.getUserClass(bean.getClass()))
                .filter(type -> type.getPackageName().startsWith("com.javaboard.controller.admin"))
                .filter(type -> !type.isAnnotationPresent(RestController.class))
                .filter(type -> type != AdminLoginPageController.class)
                .toList();

        assertThat(pages).hasSizeGreaterThanOrEqualTo(7)
                .allSatisfy(type -> assertThat(type.isAnnotationPresent(AdminPage.class)).as(type.getName()).isTrue());
    }

    @Test
    void adminPagesStayOutOfTheApiDocs() throws Exception {
        var docs = get("/v3/api-docs", "test-admin");
        assertThat(docs.statusCode()).isEqualTo(200);
        Map<String, Object> paths = JsonPath.parse(docs.body()).read("$.paths");
        assertThat(paths.keySet()).isNotEmpty().allSatisfy(path -> assertThat(path).startsWith("/api/"));
    }

    @Test
    void everyAdminPageLoadsTheSharedScriptsAndGetsTheCsrfCookie() throws Exception {
        for (var page : new String[] {DASHBOARD, PAGE, "/admin/audit-logs", "/admin/members", "/admin/member-groups",
                "/admin/withdrawn-members", "/admin/users"}) {
            var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
            try (var client = HttpClient.newBuilder().cookieHandler(cookies).build()) {
                login(client, "test-admin");
                // Without the cookie, the page itself must hand out a token before its script calls the API.
                var store = cookies.getCookieStore();
                var site = URI.create("http://localhost:" + port);
                store.get(site).stream().filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                        .forEach(cookie -> store.remove(site, cookie));
                var html = client.send(htmlRequest(page).build(), HttpResponse.BodyHandlers.ofString());

                assertThat(html.statusCode()).as(page).isEqualTo(200);
                assertThat(unversioned(html.body())).as(page).containsSubsequence(
                        "/admin/common-ui/notice.js", "/admin/common-ui/api.js", "/admin/common-ui/dialogs.js");
                assertThat(html.headers().allValues(HttpHeaders.SET_COOKIE)).as(page)
                        .anySatisfy(cookie -> assertThat(cookie).startsWith("XSRF-TOKEN="));
            }
        }
        var api = send(request("/admin/common-ui/api.js", "test-admin"));
        assertThat(api.statusCode()).isEqualTo(200);
        assertThat(api.body()).contains("X-XSRF-TOKEN", "application/problem+json", "window.adminApi");
    }
}
