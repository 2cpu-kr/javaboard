package com.javaboard.service.editor;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Optional;

/**
 * A node of the editor's document (Tiptap JSON {@code {"type": ..., "attrs": ..., "content": [...]}}). The server keeps
 * only known nodes with checked attributes ({@link #attrs}) and writes their HTML itself ({@link #render}); the
 * browser's HTML is never used.
 */
public interface DocumentNode extends DocumentPart {

    /** What a node may contain. */
    enum Content {
        /** Blocks (inline nodes among them are put into paragraphs). */
        BLOCKS,
        /** Text and line breaks (blocks among them give up their text). */
        INLINE,
        /** List items only (other blocks are put into list items). */
        LIST_ITEMS,
        /** Nothing: a leaf. */
        NONE
    }

    String type();

    Content content();

    /** Text and line breaks sit inside paragraphs; everything else is a block. */
    default boolean inline() {
        return false;
    }

    /** Whether text inside it keeps its marks (code blocks drop them). */
    default boolean keepsMarks() {
        return true;
    }

    /**
     * The attributes kept, checked and rewritten from what the browser sent ({@code attrs} may be missing or of any
     * shape); empty when the node cannot be kept at all (an image of another post, a wrong video id).
     */
    default Optional<ObjectNode> attrs(JsonNode attrs, DocumentCheck check) {
        return Optional.of(check.newObject());
    }

    /** What the node stands for in the post's plain text (search, summaries), for leaves; blocks end with a line. */
    default String plainText(JsonNode attrs) {
        return "";
    }

    /** Writes the node's HTML; {@code children} writes its content in place. */
    void render(JsonNode attrs, Html html, Runnable children, RenderContext context);
}
