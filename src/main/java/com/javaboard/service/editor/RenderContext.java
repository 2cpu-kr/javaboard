package com.javaboard.service.editor;

import java.util.Map;
import java.util.Optional;

/**
 * What a document's HTML needs from outside it: the images of the post (by id, with the address and the size shown;
 * an image that is not the post's is left out).
 */
public record RenderContext(Map<Long, ImageView> images) {

    /** An image as shown: its address and the size at most the board's width. */
    public record ImageView(String url, int width, int height) {
    }

    public static final RenderContext NONE = new RenderContext(Map.of());

    public Optional<ImageView> image(Long id) {
        return Optional.ofNullable(images.get(id));
    }
}
