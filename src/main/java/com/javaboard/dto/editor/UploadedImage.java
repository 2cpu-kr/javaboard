package com.javaboard.dto.editor;

/** An image just uploaded through the editor: its number, address and the size to show it at. */
public record UploadedImage(Long id, String url, int width, int height) {
}
