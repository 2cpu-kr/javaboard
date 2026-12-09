package com.javaboard.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code .env.bak} is the sample {@code .env} for installers (INSTALL.md "4. 환경 설정"). Every environment variable the
 * application configuration reads must be listed there (active or commented out), and it must hold only fake values:
 * this catches a variable added to {@code application*.yml} without its sample line.
 */
class EnvSampleTest {

    private static final Path SAMPLE = Path.of(".env.bak");
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Pattern YML_VARIABLE = Pattern.compile("\\$\\{([A-Z][A-Z0-9_]*)[:}]");
    private static final Pattern SAMPLE_LINE = Pattern.compile("^#? ?([A-Z][A-Z0-9_]*)=(.*)$");

    @Test
    void everyVariableTheConfigurationReadsIsInTheSample() throws IOException {
        assertThat(sampleNames()).containsAll(configurationVariables());
    }

    @Test
    void theSampleDatabasePasswordIsAPlaceholder() throws IOException {
        assertThat(Files.readAllLines(SAMPLE))
                .filteredOn(line -> line.startsWith("SPRING_DATASOURCE_PASSWORD="))
                .singleElement()
                .asString()
                .contains("change-me");
    }

    private static Set<String> configurationVariables() throws IOException {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.list(RESOURCES)) {
            for (Path file : files.filter(p -> p.getFileName().toString().matches("application.*\\.ya?ml")).toList()) {
                Matcher matcher = YML_VARIABLE.matcher(Files.readString(file));
                while (matcher.find()) {
                    names.add(matcher.group(1));
                }
            }
        }
        assertThat(names).isNotEmpty();
        return names;
    }

    private static Set<String> sampleNames() throws IOException {
        Set<String> names = new TreeSet<>();
        for (String line : Files.readAllLines(SAMPLE)) {
            Matcher matcher = SAMPLE_LINE.matcher(line.strip());
            if (matcher.matches()) {
                names.add(matcher.group(1));
            }
        }
        return names;
    }
}
