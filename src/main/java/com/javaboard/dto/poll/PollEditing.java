package com.javaboard.dto.poll;

/**
 * The poll form page: the poll's values ({@code form}); with {@code locked} members voted and only the end may change.
 */
public record PollEditing(PollForm form, boolean locked) {
}
