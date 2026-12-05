package com.javaboard.service.wordfilter;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** How banned words are found: contained anywhere, ignoring spaces, punctuation and case; allowed words excepted. */
class WordMatcherTest {

    private final WordMatcher matcher = WordMatcher.of(List.of("병신", "Admin", "ㅅㅂ"), List.of("시발점", "badminton"));

    @Test
    void aBannedWordInsideAnotherWordIsFoundEvenWhenSplitByCharacters() {
        for (var text : List.of("개병신", "병신지랄", "병 신", "병.신", "병_신!", "병\n신", "x병-*-신x")) {
            assertThat(matcher.find(text)).as(text).hasValue("병신");
        }
        assertThat(matcher.find("I am ADMIN")).hasValue("Admin");
        assertThat(matcher.find("Ａｄｍｉｎ")).as("full-width letters").hasValue("Admin");
        assertThat(matcher.find("ㅅ ㅂ")).hasValue("ㅅㅂ");
        assertThat(matcher.find("병원에 갔다가 신발을 샀다")).as("letters far apart").isEmpty();
        assertThat(matcher.find("")).isEmpty();
        assertThat(matcher.find(null)).isEmpty();
    }

    @Test
    void allowedWordsAreTakenOutBeforeLooking() {
        var withSibal = WordMatcher.of(List.of("시발"), List.of("시발점"));
        assertThat(withSibal.find("여기가 시발점이다")).isEmpty();
        assertThat(withSibal.find("시발점에서 시발")).hasValue("시발");
        assertThat(matcher.find("I play badminton")).isEmpty();
        assertThat(matcher.find("badminton admin")).hasValue("Admin");
        assertThat(WordMatcher.EMPTY.find("병신")).isEmpty();
    }

    @Test
    void listsAreTrimmedMergedAndChecked() throws Exception {
        assertThat(WordFilterText.parse(" 병신 \n\n병 신, 지랄\r\nADMIN\nadmin")).containsExactly("병신", "지랄", "ADMIN");
        assertThat(WordFilterText.parse(null)).isEmpty();
        assertThat(WordFilterText.storedForm("a, b\n a ")).hasValue("a\nb");
        assertThatThrownBy(() -> WordFilterText.parse("정상\n!!!")).hasMessageContaining("글자나 숫자가 없는 단어");
        assertThatThrownBy(() -> WordFilterText.parse("가".repeat(51))).hasMessageContaining("50자");
        var many = new StringBuilder();
        for (int i = 0; i <= WordFilterText.MAX_WORDS; i++) {
            many.append("w").append(i).append('\n');
        }
        assertThatThrownBy(() -> WordFilterText.parse(many.toString())).hasMessageContaining("1000개");
        assertThat(WordFilterText.storedForm("!!!")).isEmpty();
    }
}
