package com.javaboard.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Line-by-line source scans for patterns a project rule forbids; used by the convention tests. */
public final class SourceRules {

    private SourceRules() {
    }

    /** A forbidden pattern (case-insensitive regex) and what to say when it is found. */
    public record Rule(String description, String regex) {
        public Pattern pattern() {
            return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        }
    }

    public static boolean matches(List<Rule> rules, String text) {
        return rules.stream().anyMatch(rule -> rule.pattern().matcher(text).find());
    }

    /** Every line under the root (files ending in the extension) that matches a rule, as "file:line rule: text". */
    public static List<String> violations(Path root, String extension, List<Rule> rules) throws IOException {
        assertThat(root).isDirectory();
        var found = new ArrayList<String>();
        try (Stream<Path> files = Files.walk(root)) {
            for (var file : files.filter(path -> path.toString().endsWith(extension)).sorted().toList()) {
                var lines = Files.readAllLines(file);
                for (int i = 0; i < lines.size(); i++) {
                    for (var rule : rules) {
                        if (rule.pattern().matcher(lines.get(i)).find()) {
                            found.add(file + ":" + (i + 1) + " " + rule.description() + ": " + lines.get(i).strip());
                        }
                    }
                }
            }
        }
        return found;
    }
}
