package com.javaboard.service.editor.parts;

import com.javaboard.service.editor.DocumentMark;
import com.javaboard.service.editor.EditorFeature;
import com.javaboard.service.editor.Html;
import tools.jackson.databind.JsonNode;

import java.util.Optional;

/** A mark without attributes written as one tag ({@code <strong>}, {@code <em>}). */
public class SimpleMark implements DocumentMark {

    private final String type;
    private final EditorFeature feature;
    private final String tag;

    public SimpleMark(String type, EditorFeature feature, String tag) {
        this.type = type;
        this.feature = feature;
        this.tag = tag;
    }

    @Override
    public String type() {
        return type;
    }

    @Override
    public Optional<EditorFeature> feature() {
        return Optional.of(feature);
    }

    @Override
    public String open(JsonNode attrs, Html html) {
        html.open(tag);
        return tag;
    }
}
