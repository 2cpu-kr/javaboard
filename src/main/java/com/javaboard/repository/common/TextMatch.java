package com.javaboard.repository.common;

import com.javaboard.dto.common.TextSearch;
import org.springframework.data.jpa.domain.Specification;

/** Query conditions for {@link TextSearch}: a text attribute containing the words, ignoring case (plain {@code LIKE}). */
public final class TextMatch {

    private TextMatch() {
    }

    public static <T> Specification<T> contains(String attribute, TextSearch search) {
        var pattern = search.likePattern();
        return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), pattern, '\\');
    }

    /** Either attribute contains the words (e.g. title or content). */
    public static <T> Specification<T> eitherContains(String first, String second, TextSearch search) {
        return TextMatch.<T>contains(first, search).or(contains(second, search));
    }
}
