package com.javaboard.dto.message;

/** A member the viewer blocked: their id (to unblock), name and since when. */
public record BlockView(Long userId, String name, String since) {
}
