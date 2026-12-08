package com.javaboard.controller.board;

import com.javaboard.domain.board.Board;
import com.javaboard.domain.board.BoardGroup;
import com.javaboard.domain.board.ExtraColumn;
import com.javaboard.domain.security.AclPermission;
import com.javaboard.domain.security.AclSubjectType;
import com.javaboard.service.board.skin.BoardSkin;
import com.javaboard.service.board.skin.SkinField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Skin fields (a test market skin declaring a condition list, a region, a price and a closing date in the spare
 * columns): the post form shows them, the server checks and stores them with the post (a refusal shows next to the
 * field and saves nothing), the post page shows the set values, the edit form starts from them, and a copy keeps them
 * only on a board with the same skin. Usernames start with "skf-".
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Import(SkinFieldTest.MarketSkin.class)
class SkinFieldTest extends BoardWebTest {

    /** A market list skin keeping four values per post. */
    @TestConfiguration
    static class MarketSkin {

        @Bean
        BoardSkin testMarketSkin() {
            return new BoardSkin() {
                @Override
                public String id() {
                    return "test_market";
                }

                @Override
                public String label() {
                    return "테스트 장터";
                }

                @Override
                public String listFragment() {
                    return "board/skins/basic :: list";
                }

                @Override
                public List<SkinField> fields() {
                    return List.of(
                            SkinField.text("condition", "상태", ExtraColumn.TEXT_1).choices("판매중", "예약중", "판매완료").mandatory(),
                            SkinField.text("region", "지역", ExtraColumn.TEXT_2).maxLength(10),
                            SkinField.number("price", "가격", ExtraColumn.NUMBER_1).range(0, 100_000_000).mandatory(),
                            SkinField.date("closes", "마감일", ExtraColumn.DATE_1));
                }
            };
        }
    }

    private Board market;
    private Board otherMarket;
    private Board plain;

    @BeforeAll
    void seed() {
        members(Map.of("skf-seller", "장터판매자", "skf-manager", "장터지기"));
        BoardGroup group = openGroup("skf_group", "장터 그룹");
        market = board(group, "skf_market", "장터", true);
        otherMarket = board(group, "skf_market_b", "장터 둘", true);
        plain = board(group, "skf_plain", "일반", true);
        jdbcTemplate.update("UPDATE boards SET skin = 'test_market' WHERE id IN (?, ?)", market.getId(), otherMarket.getId());
        for (var board : List.of(market, otherMarket, plain)) {
            allow("BOARD", board.getId(), AclPermission.MANAGE, AclSubjectType.USER, userId("skf-manager"));
            grantDefaults("BOARD", board.getId());
        }
    }

    private static Map<String, String> post(String title, String condition, String region, String price, String closes) {
        var fields = fields(title, "본문", false);
        fields.put("extras[condition]", condition);
        fields.put("extras[region]", region);
        fields.put("extras[price]", price);
        fields.put("extras[closes]", closes);
        return fields;
    }

    private Map<String, Object> stored(long article) {
        return jdbcTemplate.queryForMap("SELECT extra_1, extra_2, extra_3, extra_num_1, extra_num_2, extra_date_1 "
                + "FROM articles WHERE id = ?", article);
    }

    private static String write(Board board) {
        return "/boards/" + board.getCode() + "/write";
    }

    @Test
    void theSkinsFieldsAreCheckedStoredAndShown() throws Exception {
        var seller = member("skf-seller");
        assertThat(page(seller, write(market))).contains("id=\"extra-condition\"", "<option value=\"판매중\"",
                "id=\"extra-price\"", "inputmode=\"numeric\"", "id=\"extra-closes\"", "type=\"date\"", "maxlength=\"10\"");
        assertThat(page(seller, write(plain))).doesNotContain("extra-condition");

        long id = postId(submitForm(seller, write(market), write(market),
                post("자전거 팝니다", "판매중", " 서울 ", "1,250,000", "2026-12-31")));
        assertThat(stored(id)).containsEntry("EXTRA_1", "판매중").containsEntry("EXTRA_2", "서울")
                .containsEntry("EXTRA_3", null).containsEntry("EXTRA_NUM_1", 1_250_000L).containsEntry("EXTRA_NUM_2", null)
                .containsEntry("EXTRA_DATE_1", Date.valueOf(LocalDate.of(2026, 12, 31)));
        var view = page(seller, "/boards/skf_market/" + id);
        assertThat(view).contains("class=\"skin-values ", "가격", "1,250,000", "마감일", "2026-12-31", "판매중");

        var edit = page(seller, "/boards/skf_market/" + id + "/edit");
        assertThat(edit).contains("value=\"1250000\"", "value=\"서울\"", "<option value=\"판매중\" selected=\"selected\"");
        var path = "/boards/skf_market/" + id + "/edit";
        assertThat(location(submitForm(seller, path, path, post("자전거 팝니다", "예약중", "", "1000000", ""))))
                .isEqualTo("/boards/skf_market/" + id);
        assertThat(stored(id)).containsEntry("EXTRA_1", "예약중").containsEntry("EXTRA_2", null)
                .containsEntry("EXTRA_NUM_1", 1_000_000L).containsEntry("EXTRA_DATE_1", null);
        assertThat(page(seller, "/boards/skf_market/" + id)).doesNotContain("마감일");
    }

    @Test
    void aRefusedValueShowsNextToItsFieldAndSavesNothing() throws Exception {
        var seller = member("skf-seller");
        long before = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM articles WHERE board_id = ?", Long.class, market.getId());
        for (var bad : List.of(
                Map.entry(post("가격 없음", "판매중", "", "", ""), "가격 칸을 입력하세요."),
                Map.entry(post("가격 이상", "판매중", "", "열 장", ""), "가격 칸에는 0 이상 100,000,000 이하의 숫자를 입력하세요."),
                Map.entry(post("가격 초과", "판매중", "", "100000001", ""), "100,000,000 이하"),
                Map.entry(post("상태 이상", "공짜", "", "1000", ""), "상태 칸은 목록에서 고르세요."),
                Map.entry(post("지역 김", "판매중", "아주아주아주아주긴지역", "1000", ""), "지역 칸은 10자 이하로 입력하세요."),
                Map.entry(post("날짜 이상", "판매중", "", "1000", "내일"), "마감일 칸에는 날짜를 입력하세요"))) {
            var response = submitForm(seller, write(market), write(market), bad.getKey());
            assertThat(response.statusCode()).as(bad.getValue()).isEqualTo(200);
            assertThat(response.body()).contains(bad.getValue(), "aria-invalid=\"true\"", "value=\"" + bad.getKey().get("title") + "\"");
        }
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM articles WHERE board_id = ?", Long.class, market.getId()))
                .isEqualTo(before);
    }

    @Test
    void aCopyKeepsTheValuesOnlyOnABoardWithTheSameSkin() throws Exception {
        long id = postId(submitForm(member("skf-seller"), write(market), write(market),
                post("옮길 물건", "판매중", "부산", "5000", "")));
        var manager = member("skf-manager");
        var path = "/boards/skf_market/" + id + "/copy";
        long same = postId(submitForm(manager, path, path, Map.of("target", otherMarket.getCode())));
        long other = postId(submitForm(manager, path, path, Map.of("target", plain.getCode())));
        assertThat(stored(same)).containsEntry("EXTRA_1", "판매중").containsEntry("EXTRA_NUM_1", 5000L);
        assertThat(stored(other)).containsEntry("EXTRA_1", null).containsEntry("EXTRA_NUM_1", null);
        assertThat(stored(id)).containsEntry("EXTRA_2", "부산");
    }
}
