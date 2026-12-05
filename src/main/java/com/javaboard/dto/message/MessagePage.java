package com.javaboard.dto.message;

import com.javaboard.dto.common.PageNavigation;

import java.util.List;

/** One page of a box. */
public record MessagePage(MessageBox box, List<MessageRow> rows, long total, PageNavigation nav) {

    /** The query string of page {@code number}, for {@code fragments/board :: pagination}. */
    public String link(int number) {
        return "?page=" + number;
    }
}
