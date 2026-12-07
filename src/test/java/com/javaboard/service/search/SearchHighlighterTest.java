package com.javaboard.service.search;

import com.javaboard.dto.common.SearchWords;
import com.javaboard.dto.search.Highlight;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchHighlighterTest {

    @Test
    void wordsAreSplitLowerCasedAndCapped() {
        assertThat(SearchWords.of("  Java  스프링 java a b c d ").words()).containsExactly("java", "스프링", "a", "b", "c");
        assertThat(SearchWords.of(" ").isEmpty()).isTrue();
        assertThat(SearchWords.likePattern("50%_off\\")).isEqualTo("%50\\%\\_off\\\\%");
    }

    @Test
    void matchesAreMarkedIgnoringCaseLongerWordsFirst() {
        assertThat(SearchHighlighter.parts("Spring 스프링부트", SearchWords.of("spring 스프링 스프링부트"))).containsExactly(
                new Highlight("Spring", true), new Highlight(" ", false), new Highlight("스프링부트", true));
        assertThat(SearchHighlighter.parts("없음", SearchWords.of("단어"))).containsExactly(new Highlight("없음", false));
    }

    @Test
    void theSnippetStartsNearTheFirstMatchOnOneLine() {
        var text = "가".repeat(100) + "\n찾는말 " + "나".repeat(300);
        var snippet = SearchHighlighter.snippet(text, SearchWords.of("찾는말"));
        assertThat(snippet.getFirst().text()).startsWith("…가");
        assertThat(snippet).contains(new Highlight("찾는말", true));
        assertThat(snippet.getLast().text()).endsWith("…");
        assertThat(String.join("", snippet.stream().map(Highlight::text).toList())).doesNotContain("\n")
                .hasSize(SearchHighlighter.SNIPPET_LENGTH + 2);
        assertThat(SearchHighlighter.snippet("짧은 글", SearchWords.of("없음"))).containsExactly(new Highlight("짧은 글", false));
    }
}
