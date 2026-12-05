package com.javaboard.dto.attachment;

import java.util.List;

/**
 * What the post form says about attachments: whether files can be added, the board's rules (for the hint and the
 * browser's checks) and the files the post already has (on edit, each with a "삭제" box).
 *
 * @param accept the file input's {@code accept} value, or null for any file
 */
public record AttachmentFormView(boolean enabled, int maxCount, long maxBytes, String maxSize, List<String> extensions,
                                 boolean imagesOnly, String accept, List<AttachmentView> existing) {
}
