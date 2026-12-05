package com.javaboard.dto.block;

import java.util.List;

/**
 * The bot block screen: the rules one per line, the empty User-Agent switch, robots.txt, and how many requests each
 * rule blocked since {@code since} (this server's start, memory only).
 */
public record BotBlockView(String userAgents, int ruleCount, int maxRules, boolean blockEmpty, String robotsTxt,
                           List<RuleCount> counts, String since) {

    /** One rule's blocked requests and the last time ({@code null} when none). */
    public record RuleCount(String rule, long requests, String last) {
    }
}
