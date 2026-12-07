package com.javaboard.dto.board;

import com.javaboard.dto.common.SearchField;
import com.javaboard.dto.common.TextSearch;

import java.util.List;

/**
 * A board search: what to look in (title, content and comments by default) and the words (trimmed, at most 50
 * characters; each word must be found). An empty query means no search.
 */
public record ArticleSearch(Field field, String query) implements TextSearch {

    public enum Field implements SearchField {
        ALL("제목+내용+댓글"), TITLE_CONTENT("제목+내용"), TITLE("제목"), CONTENT("내용"), COMMENT("댓글"), AUTHOR("글쓴이");

        private final String label;

        Field(String label) {
            this.label = label;
        }

        @Override
        public String label() {
            return label;
        }
    }

    public static final ArticleSearch NONE = new ArticleSearch(Field.ALL, "");

    public ArticleSearch {
        field = field == null ? Field.ALL : field;
        query = TextSearch.normalize(query);
    }

    @Override
    public List<Field> fields() {
        return List.of(Field.values());
    }
}
