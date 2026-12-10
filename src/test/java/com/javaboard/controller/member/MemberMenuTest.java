package com.javaboard.controller.member;

import com.javaboard.controller.board.BoardWebTest;
import com.javaboard.domain.board.Board;
import com.javaboard.domain.member.MemberPublicId;
import com.javaboard.initializer.member.MemberPublicIdInitializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Members are pointed at only by their random public id: every account has one (new ones when saved, older ones from
 * the start-up fill), a member's name in a list, a post and its comments opens the member menu (쪽지 보내기, 작성글
 * 보기) whose links carry only that id, never the username or the numeric id; the links lead to the message form and
 * the board searched by author, and an unknown id is not found. Usernames start with "mnu-".
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MemberMenuTest extends BoardWebTest {

    @Autowired
    private MemberPublicIdInitializer initializer;

    private Board board;

    @BeforeAll
    void seed() {
        members(Map.of("mnu-writer", "메뉴글쓴이", "mnu-reader", "메뉴독자"));
        board = board(openGroup("mnu_group", "메뉴 그룹"), "mnu_board", "메뉴 게시판", true);
    }

    private String key(String username) {
        return jdbcTemplate.queryForObject("SELECT public_id FROM users WHERE username = ?", String.class, username);
    }

    @Test
    void everyAccountHasARandomPublicId() {
        assertThat(MemberPublicId.wellFormed(key("mnu-writer"))).isTrue();
        assertThat(key("mnu-writer")).isNotEqualTo(key("mnu-reader"));

        jdbcTemplate.update("UPDATE users SET public_id = NULL WHERE username = ?", "mnu-reader");
        initializer.run(null);
        assertThat(MemberPublicId.wellFormed(key("mnu-reader"))).as("filled at start-up").isTrue();
    }

    @Test
    void namesOpenTheMemberMenuWithoutUsernameOrNumericId() throws Exception {
        var writer = member("mnu-writer");
        long post = write(writer, board, "메뉴 글", "본문");
        var path = "/boards/mnu_board/" + post;
        submitForm(writer, path, path + "/comments", Map.of("content", "메뉴 댓글"));
        var key = key("mnu-writer");
        var numeric = userId("mnu-writer");

        var reader = member("mnu-reader");
        for (var shown : new String[] {page(reader, path), page(reader, "/boards/mnu_board")}) {
            assertThat(shown).contains("member-name", "data-member-message=\"/members/" + key + "/message\"",
                            "data-member-posts=\"/members/" + key + "/posts?board=mnu_board\"")
                    .doesNotContain("mnu-writer", "/members/" + numeric + "/");
        }
        assertThat(page(reader, path).split("data-member-message=\"/members/" + key, -1)).as("the post and its comment")
                .hasSize(3);

        var message = get(reader, "/members/" + key + "/message");
        assertThat(location(message)).isEqualTo("/messages/write?to=메뉴글쓴이");
        var posts = get(reader, "/members/" + key + "/posts?board=mnu_board");
        assertThat(location(posts)).isEqualTo("/boards/mnu_board?field=AUTHOR&q=메뉴글쓴이");
        var searched = java.net.URI.create(posts.headers().firstValue("Location").orElseThrow());
        assertThat(page(reader, searched.getRawPath() + "?" + searched.getRawQuery())).contains("메뉴 글");

        assertThat(get(reader, "/members/" + numeric + "/message").statusCode()).as("a numeric id").isEqualTo(404);
        assertThat(get(reader, "/members/" + MemberPublicId.generate() + "/message").statusCode()).as("an unknown id")
                .isEqualTo(404);
    }
}
