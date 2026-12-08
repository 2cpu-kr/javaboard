package com.javaboard.domain.board;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * The values a post's board skin keeps in the spare columns (V44, {@link ExtraColumn}); every column is empty
 * ({@code null}) unless the skin uses it. Values are {@code String} (text), {@code Long} (number) or
 * {@link LocalDate} (date), already checked by the skin's fields.
 */
@Embeddable
public class ArticleExtras {

    @Column(name = "extra_1", length = ExtraColumn.MAX_TEXT_LENGTH)
    private String text1;

    @Column(name = "extra_2", length = ExtraColumn.MAX_TEXT_LENGTH)
    private String text2;

    @Column(name = "extra_3", length = ExtraColumn.MAX_TEXT_LENGTH)
    private String text3;

    @Column(name = "extra_4", length = ExtraColumn.MAX_TEXT_LENGTH)
    private String text4;

    @Column(name = "extra_5", length = ExtraColumn.MAX_TEXT_LENGTH)
    private String text5;

    @Column(name = "extra_num_1")
    private Long number1;

    @Column(name = "extra_num_2")
    private Long number2;

    @Column(name = "extra_date_1")
    private LocalDate date1;

    protected ArticleExtras() {
    }

    public static ArticleExtras empty() {
        return new ArticleExtras();
    }

    /** The value of a column; {@code null} when empty. */
    public Object get(ExtraColumn column) {
        return switch (column) {
            case TEXT_1 -> text1;
            case TEXT_2 -> text2;
            case TEXT_3 -> text3;
            case TEXT_4 -> text4;
            case TEXT_5 -> text5;
            case NUMBER_1 -> number1;
            case NUMBER_2 -> number2;
            case DATE_1 -> date1;
        };
    }

    /** These values with the given columns set ({@code null} empties a column); the other columns stay. */
    public ArticleExtras with(Map<ExtraColumn, Object> values) {
        var all = new EnumMap<ExtraColumn, Object>(ExtraColumn.class);
        for (var column : ExtraColumn.values()) {
            all.put(column, values.containsKey(column) ? values.get(column) : get(column));
        }
        var extras = new ArticleExtras();
        extras.text1 = (String) all.get(ExtraColumn.TEXT_1);
        extras.text2 = (String) all.get(ExtraColumn.TEXT_2);
        extras.text3 = (String) all.get(ExtraColumn.TEXT_3);
        extras.text4 = (String) all.get(ExtraColumn.TEXT_4);
        extras.text5 = (String) all.get(ExtraColumn.TEXT_5);
        extras.number1 = (Long) all.get(ExtraColumn.NUMBER_1);
        extras.number2 = (Long) all.get(ExtraColumn.NUMBER_2);
        extras.date1 = (LocalDate) all.get(ExtraColumn.DATE_1);
        return extras;
    }
}
