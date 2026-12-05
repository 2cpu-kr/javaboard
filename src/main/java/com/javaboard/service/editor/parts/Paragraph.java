package com.javaboard.service.editor.parts;

import com.javaboard.service.editor.DocumentCheck;
import com.javaboard.service.editor.DocumentNode;
import com.javaboard.service.editor.EditorFeature;
import com.javaboard.service.editor.Html;
import com.javaboard.service.editor.RenderContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Optional;

/** A paragraph ({@code <p>}), always kept; text that stands outside any block is put into one. */
@Component
@Order(1)
public class Paragraph implements DocumentNode {

    public static final String TYPE = "paragraph";

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public Optional<EditorFeature> feature() {
        return Optional.empty();
    }

    @Override
    public Content content() {
        return Content.INLINE;
    }

    @Override
    public Optional<ObjectNode> attrs(JsonNode attrs, DocumentCheck check) {
        var out = check.newObject();
        TextAlign.copy(attrs, out, check);
        return Optional.of(out);
    }

    @Override
    public void render(JsonNode attrs, Html html, Runnable children, RenderContext context) {
        html.open("p", "class", TextAlign.className(attrs));
        children.run();
        html.close("p");
    }
}
