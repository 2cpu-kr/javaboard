package com.javaboard.controller.board;

import com.javaboard.domain.board.Board;
import com.javaboard.domain.board.BoardAttachments;
import com.javaboard.domain.board.BoardEditor;
import com.javaboard.domain.board.BoardSettings;
import com.javaboard.domain.board.BoardVoting;
import com.javaboard.domain.board.ContentFormat;
import com.javaboard.domain.board.DeletedCommentDisplay;
import com.javaboard.domain.board.ImagePosition;
import com.javaboard.domain.board.NewMark;
import com.javaboard.domain.security.AclPermission;
import com.javaboard.domain.security.AclSubjectType;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Board skins: a gallery board lists posts as picture cards (the first image attachment, else the first editor image,
 * else a placeholder), notices stay rows above them, visitors who may list but not read get placeholders only, and a
 * board whose stored skin is unknown shows the basic list. Usernames start with "gal-".
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GallerySkinTest extends BoardWebTest {

    private Board gallery;

    @BeforeAll
    void seed() {
        members(Map.of("gal-writer", "갤러리쓴이"));
        var group = openGroup("gal_group", "갤러리 그룹");
        gallery = boardRepository.save(new Board(group, "gal_board", new BoardSettings("갤러리", null, 10,
                DeletedCommentDisplay.SHOW_TEXT, 0, true, BoardVoting.OFF, false, false,
                new BoardAttachments(true, 2, 100, "", true, ImagePosition.TOP, 800, false),
                new BoardEditor(ContentFormat.RICH, 1), new NewMark(24), "gallery")));
        // Everyone may list the board, only members read it.
        allow("BOARD", gallery.getId(), AclPermission.LIST, AclSubjectType.LEVEL, "1");
        allow("BOARD", gallery.getId(), AclPermission.READ, AclSubjectType.LEVEL, "2");
        allow("BOARD", gallery.getId(), AclPermission.WRITE, AclSubjectType.LEVEL, "2");
    }

    private long editorImage(java.net.http.HttpClient client) throws Exception {
        var write = "/boards/gal_board/write";
        var response = submitMultipart(client, write, "/boards/gal_board/images", Map.of(),
                List.of(new Part("file", "사진.png", "image/png", png(4, 3))), request("/boards/gal_board/images"));
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return JsonPath.<Number>read(response.body(), "$.id").longValue();
    }

    @Test
    void postsAreCardsWithTheirFirstPicture() throws Exception {
        var writer = member("gal-writer");
        var write = "/boards/gal_board/write";
        long withFile = postId(submitMultipart(writer, write, write, fields("첨부 사진 글", "내용", false),
                List.of(new Part("files", "사진.png", "image/png", png(40, 30)))));
        long file = jdbcTemplate.queryForObject("SELECT id FROM article_attachments WHERE article_id = ?", Long.class, withFile);
        long image = editorImage(writer);
        var rich = fields("편집기 사진 글", "글자", false);
        rich.put("contentDoc", "{\"type\":\"doc\",\"content\":[{\"type\":\"image\",\"attrs\":{\"id\":" + image + "}}]}");
        long withEditorImage = postId(submitForm(writer, write, write, rich));
        long noPicture = write(writer, gallery, "사진 없는 글", "내용");
        long notice = write(writer, gallery, "갤러리 공지", "내용");
        jdbcTemplate.update("UPDATE articles SET is_notice = TRUE WHERE id = ?", notice);

        var page = page(writer, "/boards/gal_board");
        assertThat(page).contains("gallery-list", "갤러리쓴이")
                .contains("src=\"/boards/gal_board/" + withFile + "/files/" + file + "/image\"")
                .contains("src=\"/boards/gal_board/images/" + image + "\"");
        assertThat(page).containsSubsequence("notice-row", "갤러리 공지", "gallery-list",
                "gallery-placeholder", "사진 없는 글", "gallery-image", "편집기 사진 글", "gallery-image", "첨부 사진 글");
        assertThat(page).doesNotContain("<span>번호</span>");
        assertThat(page.split("class=\"gallery-card").length - 1).isEqualTo(3);
        assertThat(page).contains("/boards/gal_board/" + noPicture, "/boards/gal_board/" + withEditorImage);

        // Signed-out visitors may list but not read, so the pictures (which need read permission) are not shown.
        var visitor = page(browser(), "/boards/gal_board");
        assertThat(visitor).contains("gallery-list", "첨부 사진 글").doesNotContain("gallery-image");
        assertThat(visitor.split("gallery-placeholder").length - 1).isEqualTo(3);
    }

    @Test
    void anUnknownStoredSkinShowsTheBasicList() throws Exception {
        var group = openGroup("gal_old_group", "옛 스킨 그룹");
        var old = board(group, "gal_old", "옛 스킨", true);
        jdbcTemplate.update("UPDATE boards SET skin = 'removed' WHERE id = ?", old.getId());
        write(member("gal-writer"), old, "옛 스킨 글", "내용");
        assertThat(page(browser(), "/boards/gal_old")).contains("<span>번호</span>", "옛 스킨 글")
                .doesNotContain("gallery-list");
    }
}
