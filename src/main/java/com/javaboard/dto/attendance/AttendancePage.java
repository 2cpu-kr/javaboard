package com.javaboard.dto.attendance;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * The attendance page: the month's calendar with the member's days, whether they may attend today and today's
 * result, the rules in numbers, the greetings and this week's ranking.
 *
 * @param attend       null for visitors and administrators (they do not attend)
 */
public record AttendancePage(Calendar calendar, Attend attend, Rules rules, Page<Greeting> greetings,
                             Ranking ranking) {

    public record Calendar(String title, String previous, String next, List<List<Day>> weeks) {
    }

    /** One calendar cell; {@code day} 0 is an empty cell before the 1st or after the last day. */
    public record Day(int day, boolean attended, boolean today) {
    }

    /** The member's state today: may attend, or what they got (null until they attend). */
    public record Attend(boolean canAttend, Result result) {
    }

    public record Result(int typedLength, int drawnLength, boolean matched, int randomPoints, int multiplier,
                         int arrivalRank, int arrivalBonus, int streakDays, int streakBonus, int points,
                         boolean deleted) {
    }

    public record Rules(int greetingLength, int minPoints, int maxPoints, int multiplier, List<Integer> arrivalBonuses,
                        int streakDays, int streakBonus, boolean pointsOn) {
    }

    public record Greeting(Long id, String nickname, Integer level, String greeting, int points, boolean matched,
                           int multiplier, int arrivalRank, int streakDays, String time, boolean mine) {
    }

    public record Ranking(String title, List<Rank> rows) {
    }

    public record Rank(int rank, String nickname, Integer level, long points, long days) {
    }
}
