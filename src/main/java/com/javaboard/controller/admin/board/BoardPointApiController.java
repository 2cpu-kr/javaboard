package com.javaboard.controller.admin.board;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.point.BoardPointRules;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.board.BoardAdminService;
import com.javaboard.service.point.BoardPointSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AdminMenu(BoardAdminService.MENU)
@RestController
@RequestMapping("/api/admin/boards/{id}/points")
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
@Tag(name = "Admin - Boards", description = "게시판 API")
public class BoardPointApiController {

    private final BoardPointSettingsService service;

    public BoardPointApiController(BoardPointSettingsService service) {
        this.service = service;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "게시판 포인트 조회")
    public BoardPointRules find(@PathVariable Long id) {
        return service.find(id);
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "게시판 포인트 저장", description = "글쓰기·읽기·댓글·글 삭제·댓글 삭제 포인트(음수는 차감). CSRF 토큰이 필요하고 BOARD_POINT_UPDATE로 감사 기록됩니다.")
    public BoardPointRules save(@PathVariable Long id, @Valid @RequestBody BoardPointRules rules) {
        return service.save(id, rules);
    }
}
