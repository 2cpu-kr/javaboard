package com.javaboard.service.editor;

import java.util.Optional;

/**
 * A part of the web editor's document the site knows: a node, a mark or an attribute. Each is a bean; a part with a
 * {@link #feature()} is kept and shown only while administrators allow that feature, one without is always kept
 * (paragraphs, text, line breaks, list items). Adding a part is adding a bean (and the matching Tiptap extension in
 * {@code src/main/editor/editor.js}).
 */
public interface DocumentPart {

    /** The feature that switches this part on and off; empty for parts that are always kept. */
    Optional<EditorFeature> feature();
}
