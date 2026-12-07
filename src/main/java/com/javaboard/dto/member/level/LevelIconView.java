package com.javaboard.dto.member.level;

/** An uploaded level icon: the name to save with the level and where it is served. */
public record LevelIconView(String iconFile, String url) {
}
