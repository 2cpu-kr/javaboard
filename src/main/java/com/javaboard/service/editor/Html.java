package com.javaboard.service.editor;

import org.springframework.web.util.HtmlUtils;

/**
 * Writes the HTML of an editor document. Tags and attribute names come only from the site's code; every text and
 * attribute value is escaped, so nothing a member typed can become markup.
 */
public final class Html {

    private final StringBuilder out = new StringBuilder();

    /** Opens {@code tag} with name/value pairs; pairs with a {@code null} value are left out. */
    public Html open(String tag, String... attributes) {
        out.append('<').append(tag);
        for (int i = 0; i + 1 < attributes.length; i += 2) {
            if (attributes[i + 1] != null) {
                out.append(' ').append(attributes[i]).append("=\"").append(escape(attributes[i + 1])).append('"');
            }
        }
        out.append('>');
        return this;
    }

    public Html close(String tag) {
        out.append("</").append(tag).append('>');
        return this;
    }

    public Html text(String text) {
        out.append(escape(text));
        return this;
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8");
    }

    @Override
    public String toString() {
        return out.toString();
    }
}
