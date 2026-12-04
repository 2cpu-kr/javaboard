package com.javaboard.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every template that renders a whole page writes the {@code site.language} setting into {@code <html lang>}.
 * Pages that replace themselves with the admin layout ({@code th:replace} on {@code <html>}) and fragment-only files
 * (no {@code <head>}) get it from the template they end up in.
 */
class TemplateLanguageTest {

    private static final Path TEMPLATES = Path.of("src/main/resources/templates");
    private static final Pattern HTML_TAG = Pattern.compile("<html\\b[^>]*>", Pattern.DOTALL);
    static final String LANG_ATTRIBUTE = "th:lang=\"${@siteLanguage.tag()}\"";

    @Test
    void everyPageTemplateTakesItsLanguageFromTheSetting() throws IOException {
        int pages = 0;
        try (Stream<Path> files = Files.walk(TEMPLATES)) {
            for (var file : files.filter(path -> path.toString().endsWith(".html")).sorted().toList()) {
                var html = Files.readString(file);
                var tag = HTML_TAG.matcher(html);
                assertThat(tag.find()).as(file + " has an <html> element").isTrue();
                if (tag.group().contains("th:replace=") || !html.contains("<head>")) {
                    continue;
                }
                assertThat(tag.group()).as(file.toString()).contains(LANG_ATTRIBUTE);
                pages++;
            }
        }
        assertThat(pages).as("the admin layout (site pages, the login page included, use layouts/ with fragments/head)").isGreaterThanOrEqualTo(1);
    }
}
