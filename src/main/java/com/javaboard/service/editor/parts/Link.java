package com.javaboard.service.editor.parts;

import com.javaboard.service.editor.DocumentCheck;
import com.javaboard.service.editor.DocumentMark;
import com.javaboard.service.editor.EditorFeature;
import com.javaboard.service.editor.Html;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A link on text: only {@code http}/{@code https} addresses with a host (never {@code javascript:}, {@code data:} or
 * relative ones), opened in a new tab without telling the target where it came from and marked as members' links
 * ({@code rel="nofollow ugc noopener noreferrer"}). A refused address leaves the text without the link.
 */
@Component
@Order(50)
public class Link implements DocumentMark {

    static final int MAX_LENGTH = 2000;
    private static final EditorFeature FEATURE = new EditorFeature("link", "링크", "http·https 주소로 가는 링크(새 탭)",
            "<a href=\"https://…\" rel=\"nofollow ugc noopener noreferrer\" target=\"_blank\">");
    private static final Pattern UNSAFE = Pattern.compile("[\\s\\p{Cntrl}<>\"'`\\\\]");

    @Override
    public String type() {
        return "link";
    }

    @Override
    public Optional<EditorFeature> feature() {
        return Optional.of(FEATURE);
    }

    @Override
    public Optional<ObjectNode> attrs(JsonNode attrs, DocumentCheck check) {
        var href = attrs == null ? null : attrs.get("href");
        return href != null && href.isString() ? safe(href.stringValue().strip()).map(url -> {
            var out = check.newObject();
            out.put("href", url);
            return out;
        }) : Optional.empty();
    }

    /** The address when it is an absolute http(s) address the site links to. */
    static Optional<String> safe(String href) {
        if (href.isEmpty() || href.length() > MAX_LENGTH || UNSAFE.matcher(href).find()) {
            return Optional.empty();
        }
        try {
            var uri = new URI(href);
            var scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            return (scheme.equals("http") || scheme.equals("https")) && uri.getHost() != null && !uri.getHost().isEmpty()
                    ? Optional.of(href) : Optional.empty();
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }

    @Override
    public String open(JsonNode attrs, Html html) {
        html.open("a", "href", attrs.get("href").stringValue(), "rel", "nofollow ugc noopener noreferrer", "target", "_blank");
        return "a";
    }
}
