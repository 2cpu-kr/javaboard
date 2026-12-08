package com.javaboard.dto.mail;

import io.swagger.v3.oas.annotations.media.Schema;

/** The SMTP server on 메일 설정; an empty value (port 0) uses the server environment's. The password is never sent. */
@Schema(description = "메일 서버 설정. 비운 값(포트 0)은 서버 환경설정 값을 씁니다. 비밀번호는 서버 환경설정(JAVABOARD_MAIL_PASSWORD)에만 둡니다.")
public record MailServerRequest(
        @Schema(example = "smtp.example.com") String host,
        @Schema(description = "1~65535, 0이면 서버 환경설정", example = "587") Integer port,
        @Schema(example = "no-reply@example.com") String username,
        @Schema(description = "STARTTLS, SSL, NONE 또는 비움", example = "STARTTLS") String security,
        @Schema(example = "Javaboard <no-reply@example.com>") String from,
        @Schema(description = "메일 안 링크의 사이트 주소(경로 없이)", example = "https://example.com") String siteUrl) {

    public MailServerRequest {
        host = host == null ? "" : host;
        port = port == null ? 0 : port;
        username = username == null ? "" : username;
        security = security == null ? "" : security;
        from = from == null ? "" : from;
        siteUrl = siteUrl == null ? "" : siteUrl;
    }
}
