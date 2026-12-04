package com.javaboard.support;

/** Helpers for asserting on rendered pages. */
public final class TestHtml {

    private TestHtml() {
    }

    /**
     * The page with content-hashed asset URLs turned back into their plain names
     * ({@code /admin/common-ui/admin-0123...cdef.css} becomes {@code /admin/common-ui/admin.css}).
     */
    public static String unversioned(String html) {
        return html.replaceAll("-[0-9a-f]{32}\\.(css|js)", ".$1");
    }
}
