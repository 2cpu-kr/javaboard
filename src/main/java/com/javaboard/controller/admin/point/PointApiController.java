package com.javaboard.controller.admin.point;

import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.point.PointGrantRequest;
import com.javaboard.dto.point.PointGrantResult;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.point.PointAdminService;
import com.javaboard.service.point.PointQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@AdminMenu(PointQueryService.MENU)
@RestController
@RequestMapping("/api/admin/points")
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
@Tag(name = "Admin - Points", description = "포인트 API")
public class PointApiController {

    private final PointAdminService service;

    public PointApiController(PointAdminService service) {
        this.service = service;
    }

    @PostMapping(value = "/grants", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "포인트 지급", description = "회원 한 명에게 포인트를 줍니다(음수는 차감). 유효기간이 적용되고 회원에게 사유와 함께 알림이 갑니다. CSRF 토큰이 필요하고 POINT_GRANT로 감사 기록됩니다.")
    public PointGrantResult grant(@Valid @RequestBody PointGrantRequest request) {
        return service.grant(request);
    }
}
