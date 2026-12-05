package com.javaboard.controller.board;

import com.javaboard.security.DatabaseUserPrincipal;
import io.swagger.v3.oas.annotations.Hidden;
import com.javaboard.service.attachment.AttachmentFileService;
import com.javaboard.service.board.BoardAccess;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.charset.StandardCharsets;

/**
 * Sends a post's attachments; the files have no web address of their own. The picture in the post
 * ({@code /image}) needs READ; the file ({@code /files/{id}}, always as a download) and the original image
 * ({@code /original}, where the board offers it) need DOWNLOAD and are recorded. Every response forbids the browser to
 * guess another type or run anything in it (sandbox), so an uploaded HTML or script file cannot act as a page.
 */
@Hidden
@RestController
public class AttachmentController {

    /** Nothing in a sent file may run, load or be framed, even if opened as a page. */
    static final String FILE_POLICY = "default-src 'none'; img-src 'self'; style-src 'unsafe-inline'; sandbox";

    private final BoardAccess access;
    private final AttachmentFileService files;

    public AttachmentController(BoardAccess access, AttachmentFileService files) {
        this.access = access;
        this.files = files;
    }

    @GetMapping("/boards/{code}/{id}/files/{fileId}/image")
    public ResponseEntity<Resource> image(@PathVariable String code, @PathVariable Long id, @PathVariable Long fileId,
                                          Authentication authentication) {
        var board = access.open(code);
        var file = files.image(board, id, fileId, access.permissions(authentication, board));
        return send(file, ContentDisposition.inline());
    }

    @GetMapping("/boards/{code}/{id}/files/{fileId}/original")
    public ResponseEntity<Resource> original(@PathVariable String code, @PathVariable Long id, @PathVariable Long fileId,
                                             @AuthenticationPrincipal DatabaseUserPrincipal principal,
                                             Authentication authentication, HttpServletRequest request) {
        var board = access.open(code);
        var file = files.original(board, id, fileId, access.permissions(authentication, board), requester(principal, request));
        return send(file, ContentDisposition.inline());
    }

    @GetMapping("/boards/{code}/{id}/files/{fileId}")
    public ResponseEntity<Resource> download(@PathVariable String code, @PathVariable Long id, @PathVariable Long fileId,
                                             @AuthenticationPrincipal DatabaseUserPrincipal principal,
                                             Authentication authentication, HttpServletRequest request) {
        var board = access.open(code);
        var file = files.download(board, id, fileId, access.permissions(authentication, board), requester(principal, request));
        return send(file, ContentDisposition.attachment());
    }

    private static AttachmentFileService.Requester requester(DatabaseUserPrincipal principal, HttpServletRequest request) {
        return new AttachmentFileService.Requester(principal == null ? null : principal.getUserId(),
                request.getRemoteAddr(), request.getHeader(HttpHeaders.USER_AGENT));
    }

    private static ResponseEntity<Resource> send(AttachmentFileService.FileToSend file, ContentDisposition.Builder disposition) {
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
