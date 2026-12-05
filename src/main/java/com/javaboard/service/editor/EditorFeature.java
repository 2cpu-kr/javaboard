package com.javaboard.service.editor;

/**
 * One thing administrators allow or forbid in the web editor (site setting {@code editor.features}): its key (the
 * Tiptap name, also used by {@code site-ui/editor.js}), what it is called, what it does and the HTML the site makes for
 * it. Declared by the {@link DocumentPart} that handles it.
 */
public record EditorFeature(String key, String label, String description, String output) {
}
