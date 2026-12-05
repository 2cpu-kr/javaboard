package com.javaboard.dto.attachment;

import com.javaboard.domain.board.ImagePosition;

import java.util.List;

/**
 * A post's attachments for its page: all of them in the file list, the images also above or below the text.
 *
 * @param canDownload whether the viewer may download (otherwise the list says why there are no links)
 */
public record PostAttachments(List<AttachmentView> files, List<AttachmentView> images, ImagePosition imagePosition,
                              boolean canDownload) {

    public static final PostAttachments NONE = new PostAttachments(List.of(), List.of(), ImagePosition.TOP, false);

    public boolean imagesAt(String position) {
        return !images.isEmpty() && imagePosition.name().equals(position);
    }
}
