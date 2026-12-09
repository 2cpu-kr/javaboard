package com.javaboard.controller.admin.board;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.board.SkinOptionsRequest;
import com.javaboard.dto.board.SkinOptionsView;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.board.BoardAdminService;
import com.javaboard.service.board.skin.SkinOptionsService;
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
@RequestMapping("/api/admin/boards/{id}/skin-options")
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
@Tag(name = "Admin - Boards", description = "게시판 API")
public class BoardSkinOptionApiController {

    private final SkinOptionsService service;

    public BoardSkinOptionApiController(SkinOptionsService service) {
        this.service = service;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "게시판 스킨 설정 조회", description = "게시판 스킨이 선언한 설정과 값. 설정이 없는 스킨은 409.")
    public SkinOptionsView find(@PathVariable Long id) {
        return service.find(id);
    }

    @PutMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "게시판 스킨 설정 저장", description = "스킨이 선언한 설정 모두를 범위 안에서. CSRF 토큰이 필요하고 BOARD_SKIN_OPTIONS_UPDATE로 감사 기록됩니다.")
    public SkinOptionsView save(@PathVariable Long id, @Valid @RequestBody SkinOptionsRequest request) {
        return service.save(id, request);
    }
}
