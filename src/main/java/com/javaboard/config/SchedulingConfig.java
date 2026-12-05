package com.javaboard.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Runs {@code @Scheduled} jobs (writing the banner statistics kept in memory). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
