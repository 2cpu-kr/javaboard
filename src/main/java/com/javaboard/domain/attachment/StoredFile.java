package com.javaboard.domain.attachment;

import com.javaboard.domain.common.ImageType;

/**
 * A file just written to the attachment folder: its random name, the name it was uploaded as, its size, and for an
 * image its type, size in pixels (when readable) and the smaller copy's name (when one was made).
 */
public record StoredFile(String storedName, String originalName, long size, ImageType imageType, Integer width,
                         Integer height, String thumbnailName) {
}
