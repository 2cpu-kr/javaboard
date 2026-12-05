package com.javaboard.service.editor;

import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One check of a document: the features allowed now, and what the walk found (images used, nodes counted).
 */
public final class DocumentCheck {

    private final Set<String> allowed;
    private final Set<Long> images = new LinkedHashSet<>();
    private int nodes;

    DocumentCheck(Set<String> allowed) {
        this.allowed = allowed;
    }

    public boolean allows(EditorFeature feature) {
        return allowed.contains(feature.key());
    }

    public ObjectNode newObject() {
        return JsonNodeFactory.instance.objectNode();
    }

    /** Notes an image the document shows; refused once there are too many. */
    public void useImage(long id) {
        images.add(id);
        if (images.size() > RichDocuments.MAX_IMAGES) {
            throw RichDocuments.refused("이미지는 한 글에 " + RichDocuments.MAX_IMAGES + "개까지 넣을 수 있습니다.");
        }
    }

    Set<Long> images() {
        return images;
    }

    /** Counts a node; false once the document has too many. */
    boolean countNode() {
        return ++nodes <= RichDocuments.MAX_NODES;
    }
}
