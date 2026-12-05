package com.javaboard.controller.board;

import com.javaboard.domain.board.Board;
import com.javaboard.domain.board.BoardGroup;
import com.javaboard.domain.board.BoardSettings;
import com.javaboard.domain.board.DeletedCommentDisplay;
import com.javaboard.domain.member.User;
import com.javaboard.domain.member.UserProfile;
import com.javaboard.domain.security.AclPermission;
import com.javaboard.domain.security.AclPolicy;
import com.javaboard.domain.security.AclSubjectType;
import com.javaboard.repository.board.BoardGroupRepository;
import com.javaboard.repository.board.BoardRepository;
import com.javaboard.repository.member.UserRepository;
import com.javaboard.support.WebIntegrationTest;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Seeding boards and members, and writing posts over HTTP, for the public board tests. */
public abstract class BoardWebTest extends WebIntegrationTest {

    protected static final String PASSWORD = "Board!pass1";
    private static final Pattern POST_ID = Pattern.compile("/boards/[a-z_]+/(\\d+)$");

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected BoardGroupRepository groupRepository;

    @Autowired
    protected BoardRepository boardRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected TransactionTemplate transactionTemplate;

    @Autowired
    protected EntityManager entityManager;

    /** Members with profiles: username → nickname. */
    protected void members(Map<String, String> nicknames) {
        var hash = passwordEncoder.encode(PASSWORD);
        transactionTemplate.executeWithoutResult(status -> nicknames.forEach((username, nickname) ->
                entityManager.persist(new UserProfile(userRepository.save(new User(username, hash)), nickname))));
    }

    /** An active group whose boards everyone reads and members write, reply to and comment on. */
    protected BoardGroup openGroup(String code, String name) {
        var group = groupRepository.save(new BoardGroup(code, name, 0, true));
        grantDefaults("BOARD_GROUP", group.getId());
        return group;
    }

    /** Everyone READ, members WRITE/REPLY/COMMENT on the resource. */
    protected void grantDefaults(String type, Long id) {
        allow(type, id, AclPermission.READ, AclSubjectType.EVERYONE, "*");
        for (var permission : new AclPermission[]{AclPermission.WRITE, AclPermission.REPLY, AclPermission.COMMENT}) {
            allow(type, id, permission, AclSubjectType.MEMBERS, "*");
        }
    }

    protected Board board(BoardGroup group, String code, String name, boolean active) {
        return board(group, code, name, active, DeletedCommentDisplay.SHOW_TEXT);
    }

    protected Board board(BoardGroup group, String code, String name, boolean active, DeletedCommentDisplay display) {
        return boardRepository.save(new Board(group, code, new BoardSettings(name, null, 5, display, 0, active)));
    }

    protected void allow(String type, Long id, AclPermission permission, AclSubjectType subject, String key) {
        aclPolicyRepository.save(AclPolicy.allow(type, String.valueOf(id), permission, subject, key));
    }

    protected String userId(String username) {
        return String.valueOf(userRepository.findByUsername(username).orElseThrow().getId());
    }

    protected HttpClient member(String username) throws Exception {
        var client = browser();
        loginMember(client, username, PASSWORD);
        return client;
    }

    protected long write(HttpClient client, Board board, String title, String content) throws Exception {
        return write(client, board, title, content, false);
    }

    protected long write(HttpClient client, Board board, String title, String content, boolean notice) throws Exception {
        var path = "/boards/" + board.getCode() + "/write";
        return postId(submitForm(client, path, path, fields(title, content, notice)));
    }

    protected long reply(HttpClient client, Board board, long parent, String title) throws Exception {
        var path = "/boards/" + board.getCode() + "/" + parent + "/reply";
        return postId(submitForm(client, path, path, fields(title, "답글 내용", false)));
    }

    protected static Map<String, String> fields(String title, String content, boolean notice) {
        var fields = new LinkedHashMap<String, String>();
        fields.put("title", title);
        fields.put("content", content);
        if (notice) {
            fields.put("notice", "true");
        }
        return fields;
    }

    protected static long postId(HttpResponse<String> response) {
        var matcher = POST_ID.matcher(location(response));
        assertThat(matcher.find()).as(location(response)).isTrue();
        return Long.parseLong(matcher.group(1));
    }

    /** The page's HTML, which must load with 200. */
    protected String page(HttpClient client, String path) throws Exception {
        var response = get(client, path);
        assertThat(response.statusCode()).as(path + "\n" + response.body()).isEqualTo(200);
        return response.body();
    }
}
