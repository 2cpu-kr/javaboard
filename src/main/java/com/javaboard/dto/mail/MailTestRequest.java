package com.javaboard.dto.mail;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "테스트 메일을 받을 주소")
public record MailTestRequest(@Schema(example = "admin@example.com") String to) {
}
