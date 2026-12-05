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

/** Headings of two sizes ({@code <h2>}, {@code <h3>}; the post's title is the page's {@code <h1>}). */
@Component
@Order(20)
public class Heading implements DocumentNode {

    private static final EditorFeature FEATURE = new EditorFeature("heading", "제목", "큰 제목·작은 제목 두 단계",
            "<h2>, <h3>");

    @Override
    public String type() {
        return "heading";
    }

    @Override
    public Optional<EditorFeature> feature() {
        return Optional.of(FEATURE);
    }

    @Override
    public Content content() {
        return Content.INLINE;
    }

    @Override
    public Optional<ObjectNode> attrs(JsonNode attrs, DocumentCheck check) {
        var out = check.newObject();
        var level = attrs == null ? null : attrs.get("level");
        out.put("level", level != null && level.isIntegralNumber() && level.asInt() >= 3 ? 3 : 2);
        TextAlign.copy(attrs, out, check);
        return Optional.of(out);
    }

    @Override
    public void render(JsonNode attrs, Html html, Runnable children, RenderContext context) {
        var tag = attrs.get("level").asInt() == 3 ? "h3" : "h2";
        html.open(tag, "class", TextAlign.className(attrs));
        children.run();
        html.close(tag);
    }
}
