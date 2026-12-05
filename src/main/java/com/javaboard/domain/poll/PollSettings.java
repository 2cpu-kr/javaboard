package com.javaboard.domain.poll;

import java.time.Instant;

/** A poll's changeable values apart from its options. */
public record PollSettings(String title, Instant startsAt, Instant endsAt, int maxChoices,
                           PollResultVisibility resultVisibility) {
}
