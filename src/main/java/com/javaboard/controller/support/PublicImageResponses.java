package com.javaboard.controller.support;

import com.javaboard.service.storage.PublicImageStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.Duration;

/** Sends a {@link PublicImageStore} image: its name never changes, so browsers and proxies may keep it for a year. */
public final class PublicImageResponses {

    private PublicImageResponses() {
    }

    public static ResponseEntity<Resource> of(PublicImageStore store, String name) {
        return store.find(name)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(image.mediaType()))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                        .<Resource>body(new FileSystemResource(image.path())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
