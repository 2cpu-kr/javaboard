package com.javaboard.service.editor.parts;

import com.javaboard.service.editor.DocumentCheck;
import com.javaboard.service.editor.DocumentMark;
import com.javaboard.service.editor.EditorFeature;
import com.javaboard.service.editor.Html;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Optional;

/** Text in one of the site's colors ({@link EditorColor}), written as a class, never a style. */
@Component
@Order(41)
public class TextColor implements DocumentMark {

    private static final EditorFeature FEATURE = new EditorFeature("textColor", "글자색",
            "정해진 6가지 색(빨강·주황·초록·파랑·보라·회색)", "<span class=\"text-color-red\"> 등");

    @Override
    public String type() {
        return "textColor";
    }

    @Override
    public Optional<EditorFeature> feature() {
        return Optional.of(FEATURE);
    }

    @Override
    public Optional<ObjectNode> attrs(JsonNode attrs, DocumentCheck check) {
        var color = attrs == null ? null : attrs.get("color");
        return color != null && color.isString() ? EditorColor.of(color.stringValue()).map(found -> {
            var out = check.newObject();
            out.put("color", found.key());
            return out;
        }) : Optional.empty();
    }

    @Override
    public String open(JsonNode attrs, Html html) {
        html.open("span", "class", EditorColor.of(attrs.get("color").stringValue()).orElseThrow().className());
        return "span";
    }
}
