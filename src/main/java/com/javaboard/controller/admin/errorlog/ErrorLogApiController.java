package com.javaboard.controller.admin.errorlog;

import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.errorlog.ErrorLogQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@AdminMenu(ErrorLogQueryService.MENU)
@RestController
@RequestMapping("/api/admin/error-logs")
@Tag(name = "Admin - Error Logs", description = "오류 기록 API")
public class ErrorLogApiController {

    private final ErrorLogQueryService service;

    public ErrorLogApiController(ErrorLogQueryService service) {
        this.service = service;
    }

    @GetMapping(value = "/{id}/stack-trace", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "스택 트레이스", description = "서버 오류 한 건의 스택 트레이스를 돌려줍니다(목록에는 없고, 펼칠 때 읽음). "
            + "없는 기록은 404, 보관하지 않은 경우 빈 문자열입니다.")
    public Map<String, String> stackTrace(@PathVariable Long id) {
        return Map.of("stackTrace", service.stackTrace(id));
    }
}
