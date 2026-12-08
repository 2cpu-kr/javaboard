package com.javaboard.service.board.skin;

import com.javaboard.domain.board.ExtraColumn;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A skin field must sit in a column of its kind, and a skin uses each name and spare column once. */
class SkinFieldDeclarationTest {

    private static BoardSkin skin(String id, List<SkinField> fields) {
        return new BoardSkin() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public String label() {
                return id;
            }

            @Override
            public String listFragment() {
                return "board/skins/basic :: list";
            }

            @Override
            public List<SkinField> fields() {
                return fields;
            }
        };
    }

    @Test
    void aFieldSitsInAColumnOfItsKind() {
        assertThat(SkinField.number("price", "가격", ExtraColumn.NUMBER_2).kind()).isEqualTo(ExtraColumn.Kind.NUMBER);
        assertThatThrownBy(() -> SkinField.number("price", "가격", ExtraColumn.TEXT_1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkinField.date("closes", "마감", ExtraColumn.NUMBER_1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkinField.text("Bad-Name", "이름", ExtraColumn.TEXT_1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SkinField.text("long", "긴 칸", ExtraColumn.TEXT_1).maxLength(256))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aSkinUsesEachNameAndColumnOnce() {
        var basic = skin("basic", List.of());
        var good = skin("market", List.of(SkinField.text("region", "지역", ExtraColumn.TEXT_1),
                SkinField.number("price", "가격", ExtraColumn.NUMBER_1)));
        assertThat(new BoardSkins(List.of(basic, good)).of("market").fields()).hasSize(2);
        var sameColumn = skin("bad", List.of(SkinField.text("region", "지역", ExtraColumn.TEXT_1),
                SkinField.text("city", "도시", ExtraColumn.TEXT_1)));
        assertThatThrownBy(() -> new BoardSkins(List.of(basic, sameColumn))).isInstanceOf(IllegalStateException.class);
        var sameName = skin("bad", List.of(SkinField.text("region", "지역", ExtraColumn.TEXT_1),
                SkinField.text("region", "지역 둘", ExtraColumn.TEXT_2)));
        assertThatThrownBy(() -> new BoardSkins(List.of(basic, sameName))).isInstanceOf(IllegalStateException.class);
    }
}
