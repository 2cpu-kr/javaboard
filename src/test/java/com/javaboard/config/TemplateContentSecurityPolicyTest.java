package com.javaboard.config;

import com.javaboard.support.SourceRules.Rule;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static com.javaboard.support.SourceRules.matches;
import static com.javaboard.support.SourceRules.violations;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pages are served with {@link SecurityConfig#CONTENT_SECURITY_POLICY} ({@code script-src 'self'; style-src 'self'}),
 * so the browser silently ignores inline scripts, inline styles and {@code on*} handlers. This scans every template
 * and admin script for them, and for assets not linked through Thymeleaf (which adds the content hash).
 */
class TemplateContentSecurityPolicyTest {

    private static final Path TEMPLATES = Path.of("src/main/resources/templates");
    private static final Path ADMIN_SCRIPTS = Path.of("src/main/resources/static/admin");

    private static final List<Rule> TEMPLATE_RULES = List.of(
            new Rule("inline <script> (use th:src to a file under static/)", "<script(?![^>]*\\bth:src=)[^>]*>"),
            new Rule("<style> element (add Tailwind classes instead)", "<style\\b"),
            new Rule("style attribute", "\\s(?:th:)?style="),
            new Rule("on* event handler attribute (bind it in the page script)", "\\s(?:th:)?on[a-z]+="),
            new Rule("asset not linked with th:src/th:href (no content hash)", "\\s(?:src|href)=\"/[^\"]*\\.(?:css|js)\""),
            new Rule("external script or stylesheet", "<(?:script|link)\\b[^>]*(?:src|href)=\"(?:https?:)?//"));

    private static final List<Rule> SCRIPT_RULES = List.of(
            new Rule("style attribute in generated HTML (set classes instead)", "\\sstyle=[\"']"),
            new Rule("on* handler in generated HTML (use addEventListener)", "\\son[a-z]+=[\"']"),
            new Rule("eval or string code", "\\beval\\(|new Function\\("));

    @Test
    void templatesHaveNoInlineScriptsStylesOrUnhashedAssets() throws IOException {
        assertThat(violations(TEMPLATES, ".html", TEMPLATE_RULES)).isEmpty();
    }

    @Test
    void adminScriptsDoNotGenerateInlineStylesOrHandlers() throws IOException {
        assertThat(violations(ADMIN_SCRIPTS, ".js", SCRIPT_RULES)).isEmpty();
    }

    @Test
    void theRulesCatchWhatTheyDescribe() {
        assertThat(matches(TEMPLATE_RULES, "<script>alert(1)</script>")).isTrue();
        assertThat(matches(TEMPLATE_RULES, "<script defer th:src=\"@{/admin/a.js}\"></script>")).isFalse();
        assertThat(matches(TEMPLATE_RULES, "<div style=\"color:red\">")).isTrue();
        assertThat(matches(TEMPLATE_RULES, "<button onclick=\"go()\">")).isTrue();
        assertThat(matches(TEMPLATE_RULES, "<link rel=\"stylesheet\" href=\"/admin/common-ui/admin.css\">")).isTrue();
        assertThat(matches(TEMPLATE_RULES, "<link rel=\"stylesheet\" th:href=\"@{/admin/common-ui/admin.css}\">")).isFalse();
        assertThat(matches(TEMPLATE_RULES, "<script th:src=\"@{x}\" src=\"https://cdn.example.com/x.js\"></script>")).isTrue();
        assertThat(matches(SCRIPT_RULES, "row.innerHTML = '<td style=\"x\">'")).isTrue();
        assertThat(matches(SCRIPT_RULES, "button.addEventListener('click', go)")).isFalse();
    }
}
