package com.javaboard.service.attachment;

import com.javaboard.domain.board.BoardAttachments;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/**
 * The server's own ceiling for one attachment ({@code javaboard.attachment.max-file-size}), above any board's setting,
 * kept equal to {@code spring.servlet.multipart.max-file-size} (a larger request is refused before it reaches a page).
 */
@Component
public class AttachmentLimits {

    private final long serverMaxBytes;

    public AttachmentLimits(@Value("${javaboard.attachment.max-file-size:20MB}") DataSize serverMax) {
        this.serverMaxBytes = serverMax.toBytes();
    }

    /** The largest file a board accepts now: its own limit, at most the server's. */
    public long maxBytes(BoardAttachments rules) {
        return Math.min(rules.maxBytes(), serverMaxBytes);
    }

    public long serverMaxBytes() {
        return serverMaxBytes;
    }
}
