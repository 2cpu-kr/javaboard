package com.javaboard.domain.board;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A board's attachment rules: whether posts may carry files, how many and how big each (KB), which extensions
 * ({@code extensions}: lower case, comma separated, empty = any) or only images, and how image attachments show: above
 * or below the text, at most {@code imageWidth} pixels wide, with or without a way to open the original.
 */
public record BoardAttachments(boolean enabled, int maxCount, int maxKb, String extensions, boolean imagesOnly,
                               ImagePosition imagePosition, int imageWidth, boolean originalView) {

    public static final int MAX_COUNT = 20;
    public static final int MIN_IMAGE_WIDTH = 100;
    public static final int MAX_IMAGE_WIDTH = 2000;
    public static final BoardAttachments OFF = new BoardAttachments(false, 5, 5120, "", false, ImagePosition.TOP, 800, false);

    public BoardAttachments {
        extensions = normalize(extensions);
        imagePosition = imagePosition == null ? ImagePosition.TOP : imagePosition;
    }

    /** Extensions as typed (commas, spaces, dots, any case) in their stored form: "pdf,zip,hwp". */
    public static String normalize(String extensions) {
        return String.join(",", list(extensions));
    }

    private static List<String> list(String extensions) {
        return Arrays.stream((extensions == null ? "" : extensions).split("[\\s,;]+"))
                .map(extension -> extension.strip().toLowerCase(Locale.ROOT).replaceFirst("^\\.+", ""))
                .filter(extension -> !extension.isEmpty()).distinct().toList();
    }

    /** The accepted extensions; empty means any. */
    public List<String> extensionList() {
        return list(extensions);
    }

    /** Whether a file name's extension is accepted (images-only is checked on the content, not here). */
    public boolean acceptsName(String fileName) {
        var accepted = extensionList();
        if (accepted.isEmpty()) {
            return true;
        }
        int dot = fileName.lastIndexOf('.');
        return dot >= 0 && accepted.contains(fileName.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    public long maxBytes() {
        return maxKb * 1024L;
    }
}
