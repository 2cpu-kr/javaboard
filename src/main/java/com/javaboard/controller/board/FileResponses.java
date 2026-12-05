package com.javaboard.controller.board;

import com.javaboard.service.storage.FileToSend;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/**
 * Responses carrying a member's uploaded file (attachments, editor images): the browser may not guess another type or
 * run anything in it, even when it is opened as a page (sandbox), and it is not kept in shared caches.
 */
final class FileResponses {

    /** Nothing in a sent file may run, load or be framed, even if opened as a page. */
    static final String FILE_POLICY = "default-src 'none'; img-src 'self'; style-src 'unsafe-inline'; sandbox";

    private FileResponses() {
    }

    static ResponseEntity<Resource> send(FileToSend file, ContentDisposition.Builder disposition) {
        var type = file.mediaType() == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(file.mediaType());
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.filename(file.name(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", FILE_POLICY)
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(new FileSystemResource(file.path()));
    }
}
