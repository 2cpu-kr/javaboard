package com.javaboard.domain.attendance;

/**
 * How one attendance's points are made: the random points, times {@code multiplier} when the typed length matched the
 * drawn one (1 otherwise), plus the arrival bonus of the first members of the day and the bonus of every N days in a
 * row.
 */
public record AttendancePoints(int typedLength, int drawnLength, int randomPoints, int multiplier, int arrivalRank,
                               int arrivalBonus, int streakDays, int streakBonus) {

    public boolean matched() {
        return typedLength == drawnLength;
    }

    public int total() {
        return Math.addExact(Math.addExact(Math.multiplyExact(randomPoints, multiplier), arrivalBonus), streakBonus);
    }
}
