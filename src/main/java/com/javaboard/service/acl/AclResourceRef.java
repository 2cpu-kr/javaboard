package com.javaboard.service.acl;

/** One resource that access rules are set on: its kind ({@link AclResourceType#type()}) and key, e.g. BOARD 12. */
public record AclResourceRef(String type, String key) {

    @Override
    public String toString() {
        return type + ":" + key;
    }
}
