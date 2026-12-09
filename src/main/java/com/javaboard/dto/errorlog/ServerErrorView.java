package com.javaboard.dto.errorlog;

/**
 * One server error for administrators.
 *
 * @param type     the exception's simple class name
 * @param fullType the exception's class name with its package
 */
public record ServerErrorView(Long id, String time, int status, String method, String path, String type,
                              String fullType, String message, String stackTrace, String member, String ipAddress,
                              String userAgent) {
}
