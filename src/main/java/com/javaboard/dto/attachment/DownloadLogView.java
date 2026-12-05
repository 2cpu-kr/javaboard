package com.javaboard.dto.attachment;

/**
 * One row of the download history for administrators.
 *
 * @param link the post's address while it exists, otherwise null
 */
public record DownloadLogView(Long id, String time, String board, String fileName, String type, String link,
                              String member, String ipAddress, String userAgent) {
}
