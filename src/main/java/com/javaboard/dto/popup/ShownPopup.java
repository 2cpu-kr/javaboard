package com.javaboard.dto.popup;

/**
 * A popup as a site page draws it ({@code fragments/popup}). {@code key} changes whenever the popup is edited, so a
 * "다시 보지 않기" kept in the browser for an older version does not hide it. The body is {@code html} (web editor,
 * written by the site) or {@code text}. {@code clickUrl} is the counted link address ({@code null}: no link).
 * {@code hideLabel} is the "다시 보지 않기" box's text ({@code null}: none).
 */
public record ShownPopup(Long id, String key, String name, String type, int width, int height, Integer top,
                         Integer left, String backgroundUrl, boolean rich, String html, String text, String clickUrl,
                         boolean newWindow, int hideDays, String hideLabel) {

    /** The box's text for {@code days}: "오늘 하루 보지 않기", "N일 동안 보지 않기", or null for 0. */
    public static String hideLabel(int days) {
        return days <= 0 ? null : days == 1 ? "오늘 하루 보지 않기" : days + "일 동안 보지 않기";
    }
}
