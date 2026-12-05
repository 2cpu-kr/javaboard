package com.javaboard.domain.common;

import java.util.Arrays;
import java.util.Optional;

/**
 * The images the site shows (banners, post attachments): PNG, JPEG, GIF and WebP, recognized by how their content
 * starts, never by an uploaded name or type, so an HTML or SVG file cannot pass as an image.
 */
public enum ImageType {
    PNG("png", "image/png"),
    JPEG("jpg", "image/jpeg"),
    GIF("gif", "image/gif"),
    WEBP("webp", "image/webp");

    /** How many bytes {@link #of(byte[])} needs. */
    public static final int HEAD_LENGTH = 12;

    private final String extension;
    private final String mediaType;

    ImageType(String extension, String mediaType) {
        this.extension = extension;
        this.mediaType = mediaType;
    }

    public String extension() {
        return extension;
    }

    public String mediaType() {
        return mediaType;
    }

    /** How many bytes of a WebP file {@link #webpSize} reads. */
    public static final int WEBP_HEAD_LENGTH = 30;

    /**
     * The width and height of a WebP picture from its first {@value #WEBP_HEAD_LENGTH} bytes (lossy VP8, lossless VP8L
     * or extended VP8X), which Java's image readers do not know; empty for anything else.
     */
    public static Optional<int[]> webpSize(byte[] head) {
        if (head.length < WEBP_HEAD_LENGTH || of(head).orElse(null) != WEBP) {
            return Optional.empty();
        }
        var chunk = new String(head, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
        return switch (chunk) {
            case "VP8X" -> Optional.of(new int[] {1 + little(head, 24, 3), 1 + little(head, 27, 3)});
            case "VP8 " -> Optional.of(new int[] {little(head, 26, 2) & 0x3FFF, little(head, 28, 2) & 0x3FFF});
            case "VP8L" -> {
                int bits = little(head, 21, 4);
                yield Optional.of(new int[] {1 + (bits & 0x3FFF), 1 + ((bits >>> 14) & 0x3FFF)});
            }
            default -> Optional.empty();
        };
    }

    private static int little(byte[] bytes, int offset, int length) {
        int value = 0;
        for (int i = length - 1; i >= 0; i--) {
            value = (value << 8) | (bytes[offset + i] & 0xFF);
        }
        return value;
    }

    /** The type of an image whose content starts with {@code head} (at least {@value #HEAD_LENGTH} bytes). */
    public static Optional<ImageType> of(byte[] head) {
        if (startsWith(head, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return Optional.of(PNG);
        }
        if (startsWith(head, 0, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(JPEG);
        }
        if (startsWith(head, 0, 'G', 'I', 'F', '8') && head.length > 5 && (head[4] == '7' || head[4] == '9') && head[5] == 'a') {
            return Optional.of(GIF);
        }
        if (startsWith(head, 0, 'R', 'I', 'F', 'F') && startsWith(head, 8, 'W', 'E', 'B', 'P')) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    /** The type a stored name ends with ({@code .png}, ...). */
    public static Optional<ImageType> byExtension(String name) {
        return Arrays.stream(values()).filter(type -> name.endsWith("." + type.extension)).findFirst();
    }

    private static boolean startsWith(byte[] bytes, int offset, int... expected) {
        if (bytes.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((bytes[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
