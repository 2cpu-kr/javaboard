package com.javaboard.dto.point;

/** Points given (positive entries) and taken (negative entries, as a negative number) under a filter. */
public record PointTotals(long given, long taken) {
}
