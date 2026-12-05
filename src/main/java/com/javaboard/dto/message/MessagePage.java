package com.javaboard.dto.message;

import com.javaboard.dto.common.PageNavigation;

import java.util.List;

/** One page of a box, with the search that found its rows ({@link MessageSearch#NONE} when not searching). */
public record MessagePage(MessageBox box, List<MessageRow> rows, long total, PageNavigation nav, MessageSearch search) {
}
