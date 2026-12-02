package com.javaboard.controller.admin;

import com.javaboard.dto.settings.SiteSettingResponse;
import com.javaboard.service.settings.SiteSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/settings")
@Tag(name = "Admin - Site Settings", description = "사이트 설정 관리 API")
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class SiteSettingAdminController {

    private final SiteSettingService service;

    public SiteSettingAdminController(SiteSettingService service) {
        this.service = service;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "사이트 설정 전체 조회", description = "저장된 모든 설정을 키 오름차순으로 반환합니다.",
            security = @SecurityRequirement(name = "basicAuth"))
    @ApiResponse(responseCode = "200", description = "조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "인증 필요", content = @Content)
    @ApiResponse(responseCode = "403", description = "관리자 권한 필요", content = @Content)
    public List<SiteSettingResponse> findAll() {
        return service.findAll();
    }
}
