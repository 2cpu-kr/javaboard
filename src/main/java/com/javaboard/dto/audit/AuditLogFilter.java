package com.javaboard.dto.audit;

import com.javaboard.dto.common.SearchWords;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;

/**
 * What an audit log screen is narrowed to: words found in the account, IP, action or what it went to ({@code q}),
 * days in the service time zone ({@code from}, {@code to}, both included, either may be left out), and on the
 * security log only successes or only failures ({@code outcome}). Nothing set shows every row.
 *
 * @param success true for successes only, false for failures only, null for both
 */
public record AuditLogFilter(String query, LocalDate from, LocalDate to, Boolean success) {

    /** Longest query kept; the rest is cut off. */
    public static final int MAX_QUERY = 50;
    public static final String SUCCESS = "success";
    public static final String FAILURE = "failure";

    public static final AuditLogFilter NONE = new AuditLogFilter("", null, null, null);

    public AuditLogFilter {
        query = query == null ? "" : query.strip();
        if (query.length() > MAX_QUERY) {
            query = query.substring(0, MAX_QUERY);
        }
        if (from != null && to != null && from.isAfter(to)) {
            var swap = from;
            from = to;
            to = swap;
        }
    }

    /** From request parameters; an outcome other than {@value #SUCCESS} or {@value #FAILURE} means both. */
    public static AuditLogFilter of(String query, LocalDate from, LocalDate to, String outcome) {
        return new AuditLogFilter(query, from, to, SUCCESS.equals(outcome) ? Boolean.TRUE
                : FAILURE.equals(outcome) ? Boolean.FALSE : null);
    }

    public boolean isEmpty() {
        return query.isEmpty() && from == null && to == null && success == null;
    }

    public SearchWords words() {
        return SearchWords.of(query);
    }

    /** {@value #SUCCESS}, {@value #FAILURE} or empty, for the form. */
    public String outcome() {
        return success == null ? "" : success ? SUCCESS : FAILURE;
    }

    /** The screen's address keeping this filter, for the page links, e.g. {@code /admin/security-logs?outcome=failure}. */
    public String link(String path) {
        var parts = new ArrayList<String>();
        if (!query.isEmpty()) {
            parts.add("q=" + URLEncoder.encode(query, StandardCharsets.UTF_8));
        }
        if (from != null) {
            parts.add("from=" + from);
        }
        if (to != null) {
            parts.add("to=" + to);
        }
        if (success != null) {
            parts.add("outcome=" + outcome());
        }
        return parts.isEmpty() ? path : path + "?" + String.join("&", parts);
    }
}
