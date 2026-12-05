package com.javaboard.dto.analytics;

import java.time.LocalDate;

/** One day of the User-Agent statistics: requests, blocked requests and how many different User-Agents. */
public record AgentDayTotal(LocalDate day, long requests, long blocked, long agents) {
}
