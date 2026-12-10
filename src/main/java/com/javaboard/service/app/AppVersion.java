package com.javaboard.service.app;

import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * An app version such as {@code 1.4.2}: up to four whole numbers joined by dots, compared number by number
 * ({@code 1.10} is newer than {@code 1.9}; missing parts count as 0, so {@code 1.2} equals {@code 1.2.0}).
 */
public record AppVersion(int[] parts) implements Comparable<AppVersion> {

    private static final Pattern FORMAT = Pattern.compile("\\d{1,6}(\\.\\d{1,6}){0,3}");

    /** The version in {@code text}; a build suffix after {@code +} or {@code -} ({@code 1.2.0+15}) is ignored. */
    public static Optional<AppVersion> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        var core = text.strip().split("[+-]", 2)[0];
        if (!FORMAT.matcher(core).matches()) {
            return Optional.empty();
        }
        return Optional.of(new AppVersion(Arrays.stream(core.split("\\.")).mapToInt(Integer::parseInt).toArray()));
    }

    /** A setting's value: empty (no version) or a version in its plain form. */
    public static Optional<String> normalizeSetting(String value) {
        if (value == null || value.isBlank()) {
            return Optional.of("");
        }
        return parse(value).map(AppVersion::toString);
    }

    /** Whether {@code version} is known and older than {@code than}, when that is set. */
    public static boolean olderThan(Optional<AppVersion> version, Optional<AppVersion> than) {
        return version.isPresent() && than.filter(version.get()::olderThan).isPresent();
    }

    public boolean olderThan(AppVersion other) {
        return compareTo(other) < 0;
    }

    @Override
    public int compareTo(AppVersion other) {
        for (int i = 0; i < Math.max(parts.length, other.parts.length); i++) {
            int compared = Integer.compare(part(i), other.part(i));
            if (compared != 0) {
                return compared;
            }
        }
        return 0;
    }

    private int part(int index) {
        return index < parts.length ? parts[index] : 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AppVersion version && compareTo(version) == 0;
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(Arrays.stream(parts).limit(lastNonZero() + 1).toArray());
    }

    private int lastNonZero() {
        for (int i = parts.length - 1; i >= 0; i--) {
            if (parts[i] != 0) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public String toString() {
        return String.join(".", Arrays.stream(parts).mapToObj(String::valueOf).toList());
    }
}
