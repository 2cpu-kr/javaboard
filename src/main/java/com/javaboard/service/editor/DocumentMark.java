package com.javaboard.service.editor;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Optional;

/** A mark on text ({@code {"type": "bold"}}), kept and written like a {@link DocumentNode}. */
public interface DocumentMark extends DocumentPart {

    String type();

    /** The attributes kept; empty when the mark is dropped (a link to a refused address). */
    default Optional<ObjectNode> attrs(JsonNode attrs, DocumentCheck check) {
        return Optional.of(check.newObject());
    }

    /** Opens the mark around its text; returns the tag to close. */
    String open(JsonNode attrs, Html html);
}
