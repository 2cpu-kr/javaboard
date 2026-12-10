package com.javaboard.repository.errorlog;

import java.time.Instant;

/**
 * A server error without its stack trace, for the list ({@code hasStackTrace}: whether one is kept, read apart with
 * {@link ServerErrorRepository#findStackTrace}).
 */
public record ServerErrorSummary(Long id, Instant createdAt, int status, String method, String path,
                                 String exceptionType, String message, Long userId, String ipAddress,
                                 String userAgent, boolean hasStackTrace) {
}
