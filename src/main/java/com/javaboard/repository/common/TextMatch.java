package com.javaboard.repository.common;

import com.javaboard.dto.common.SearchWords;
import com.javaboard.dto.common.TextSearch;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

/**
 * Query conditions for searches: every word of the search ({@link SearchWords}) found, ignoring case, in one of the
 * places to look (plain {@code LIKE} on lower case, so any database runs it; PostgreSQL speeds it up with trigram
 * indexes, V35).
 */
public final class TextMatch {

    /** One place a word may be found, e.g. a text attribute or a related row. */
    @FunctionalInterface
    public interface Place<T> {
        Predicate contains(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder cb, String likePattern);
    }

    private TextMatch() {
    }

    /** A text attribute of the entity, compared in lower case. */
    public static <T> Place<T> attribute(String name) {
        return (root, query, cb, pattern) -> cb.like(cb.lower(root.get(name)), pattern, '\\');
    }

    /** Every word is in at least one of the places; no words, nothing matches. */
    public static <T> Specification<T> everyWord(SearchWords words, List<Place<T>> places) {
        return (root, query, cb) -> {
            if (words.isEmpty()) {
                return cb.disjunction();
            }
            return cb.and(words.words().stream().map(SearchWords::likePattern)
                    .map(pattern -> cb.or(places.stream().map(place -> place.contains(root, query, cb, pattern))
                            .toArray(Predicate[]::new)))
                    .toArray(Predicate[]::new));
        };
    }

    public static <T> Specification<T> contains(String attribute, TextSearch search) {
        return everyWord(search.words(), List.of(attribute(attribute)));
    }

    /** Every word in either attribute (e.g. title or content). */
    public static <T> Specification<T> eitherContains(String first, String second, TextSearch search) {
        return everyWord(search.words(), List.of(attribute(first), attribute(second)));
    }
}
