package com.javaboard.service.editor;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Every part of the editor's document the site knows ({@link DocumentNode}, {@link DocumentMark} and other
 * {@link DocumentPart} beans, in their {@code @Order}): what is kept and how it is written, and the features
 * administrators switch.
 */
@Component
public class DocumentSchema {

    private final Map<String, DocumentNode> nodes = new LinkedHashMap<>();
    private final Map<String, DocumentMark> marks = new LinkedHashMap<>();
    private final List<EditorFeature> features = new ArrayList<>();

    public DocumentSchema(List<DocumentPart> parts) {
        for (var part : parts) {
            if (part instanceof DocumentNode node && nodes.put(node.type(), node) != null) {
                throw new IllegalStateException("Two editor nodes of type " + node.type());
            }
            if (part instanceof DocumentMark mark && marks.put(mark.type(), mark) != null) {
                throw new IllegalStateException("Two editor marks of type " + mark.type());
            }
            part.feature().ifPresent(feature -> {
                if (features.stream().anyMatch(known -> known.key().equals(feature.key()))) {
                    throw new IllegalStateException("Two editor features named " + feature.key());
                }
                features.add(feature);
            });
        }
    }

    public Optional<DocumentNode> node(String type) {
        return Optional.ofNullable(type == null ? null : nodes.get(type));
    }

    public Optional<DocumentMark> mark(String type) {
        return Optional.ofNullable(type == null ? null : marks.get(type));
    }

    /** The features administrators switch, in the order shown. */
    public List<EditorFeature> features() {
        return List.copyOf(features);
    }
}
