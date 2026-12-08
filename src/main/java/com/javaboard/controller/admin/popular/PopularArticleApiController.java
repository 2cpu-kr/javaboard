package com.javaboard.controller.admin.popular;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.popular.PopularArticleAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@AdminMenu(PopularArticleAdminService.MENU)
@RestController
@RequestMapping("/api/admin/popular-articles")
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
@Tag(name = "Admin - Popular Posts", description = "인기글 API")
public class PopularArticleApiController {

    private final PopularArticleAdminService service;

    public PopularArticleApiController(PopularArticleAdminService service) {
        this.service = service;
    }

    @PutMapping("/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "인기글 삭제(차단)", description = "인기글에서 빼고 다시 등록되지 않게 막습니다. 이미 차단된 글은 그대로입니다. "
            + "CSRF 토큰이 필요하고 POPULAR_ARTICLE_BLOCK으로 감사 기록됩니다.")
    public void block(@PathVariable Long id) {
        service.block(id);
    }

    @DeleteMapping("/{id}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "인기글 차단 해제", description = "차단한 글을 인기글로 돌려놓습니다. CSRF 토큰이 필요하고 POPULAR_ARTICLE_UNBLOCK으로 감사 기록됩니다.")
    public void unblock(@PathVariable Long id) {
        service.unblock(id);
    }
}
