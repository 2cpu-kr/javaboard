package com.javaboard.dto.analytics;

/** One User-Agent's requests and blocked requests over a period. */
public record AgentTotal(String userAgent, long requests, long blocked) {
}
