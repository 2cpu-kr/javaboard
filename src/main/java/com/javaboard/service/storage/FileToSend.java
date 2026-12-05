package com.javaboard.service.storage;

import java.nio.file.Path;

/** A stored file a controller sends: where it is, the name it is sent as and its media type ({@code null} = unknown). */
public record FileToSend(Path path, String name, String mediaType) {
}
