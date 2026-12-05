package com.javaboard.service.wordfilter;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * How text and word lists are compared: both are reduced to their letters and digits in lower case (NFKC, so
 * full-width "ＡＤＭＩＮ" is "admin"), which makes "병 신", "병.신" and "병_신" all "병신". Stored lists are one word per
 * line, trimmed and without repeats.
 */
public final class WordFilterText {

    /** The most words one list may have. */
    public static final int MAX_WORDS = 1000;
    /** The longest word, in characters. */
    public static final int MAX_WORD_LENGTH = 50;

    private WordFilterText() {
    }

    /** Letters and digits only, lower case; {@code ""} for {@code null}. */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        var builder = new StringBuilder(text.length());
        Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).codePoints()
                .filter(Character::isLetterOrDigit).forEach(builder::appendCodePoint);
        return builder.toString();
    }

    /**
     * The words of a list as typed (one per line or separated by commas), trimmed, in order, without blanks or words
     * that compare equal. Fails with the reason when a word has no letter or digit, is too long, or there are too many.
     */
    public static List<String> parse(String value) throws InvalidListException {
        var words = new LinkedHashMap<String, String>();
        for (var part : (value == null ? "" : value).split("[\\r\\n,]+")) {
            var word = part.strip();
            if (word.isEmpty()) {
                continue;
            }
            if (word.length() > MAX_WORD_LENGTH) {
                throw new InvalidListException("단어는 " + MAX_WORD_LENGTH + "자까지 입력할 수 있습니다: " + word.substring(0, 20) + "…");
            }
            var normalized = normalize(word);
            if (normalized.isEmpty()) {
                throw new InvalidListException("글자나 숫자가 없는 단어는 등록할 수 없습니다: " + word);
            }
            words.putIfAbsent(normalized, word);
        }
        if (words.size() > MAX_WORDS) {
            throw new InvalidListException("단어는 " + MAX_WORDS + "개까지 등록할 수 있습니다.");
        }
        return new ArrayList<>(words.values());
    }

    /** The list in its stored form (one word per line), or empty when it cannot be stored. */
    public static Optional<String> storedForm(String value) {
        try {
            return Optional.of(String.join("\n", parse(value)));
        } catch (InvalidListException e) {
            return Optional.empty();
        }
    }

    /** Why a typed list cannot be stored. */
    public static final class InvalidListException extends Exception {
        public InvalidListException(String message) {
            super(message);
        }
    }
}
