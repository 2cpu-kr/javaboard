package com.javaboard.service.editor.parts;

import com.javaboard.service.editor.DocumentNode;
import com.javaboard.service.editor.EditorFeature;
import com.javaboard.service.editor.Html;
import com.javaboard.service.editor.RenderContext;
import tools.jackson.databind.JsonNode;

import java.util.Optional;

/** A node without attributes written as one tag around its content ({@code <blockquote>}, {@code <li>}, {@code <hr>}). */
public class SimpleNode implements DocumentNode {

    private final String type;
    private final EditorFeature feature;
    private final Content content;
    private final String tag;

    public SimpleNode(String type, EditorFeature feature, Content content, String tag) {
        this.type = type;
        this.feature = feature;
        this.content = content;
        this.tag = tag;
    }

    @Override
    public String type() {
        return type;
    }

    @Override
    public Optional<EditorFeature> feature() {
        return Optional.ofNullable(feature);
    }

    @Override
    public Content content() {
        return content;
    }

    @Override
    public void render(JsonNode attrs, Html html, Runnable children, RenderContext context) {
        html.open(tag);
        if (content != Content.NONE) {
            children.run();
            html.close(tag);
        }
    }
}
