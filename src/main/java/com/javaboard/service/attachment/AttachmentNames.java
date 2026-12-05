package com.javaboard.service.attachment;

import java.util.Locale;

/** Names and sizes of attachments as people see them. */
public final class AttachmentNames {

    static final int MAX_LENGTH = 255;

    private AttachmentNames() {
    }

    /**
     * The name an upload is kept and downloaded as: the last part of the sent path, without control characters, at
     * most {@value #MAX_LENGTH} characters (the end, with the extension, is kept); "file" when nothing is left.
     */
    public static String clean(String uploaded) {
        var name = uploaded == null ? "" : uploaded;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        var builder = new StringBuilder(name.length());
        name.codePoints().filter(c -> !Character.isISOControl(c)).forEach(builder::appendCodePoint);
        name = builder.toString().strip();
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return "file";
        }
        return name.length() <= MAX_LENGTH ? name : name.substring(name.length() - MAX_LENGTH);
    }

    /** "512B", "12.3KB", "4.5MB". */
    public static String size(long bytes) {
        if (bytes < 1024) {
            return bytes + "B";
        }
        if (bytes < 1024 * 1024) {
            return trim(bytes / 1024.0) + "KB";
        }
        return trim(bytes / (1024.0 * 1024)) + "MB";
    }

    private static String trim(double value) {
        var text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
