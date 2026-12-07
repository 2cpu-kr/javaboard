package com.javaboard.dto.attendance;

import java.util.List;

/** The attendance admin screen: the settings and one day's attendance in arrival order (deleted ones too). */
public record AttendanceAdminView(AttendanceSettingsRequest settings, String date, String previous, String next,
                                  List<Row> rows) {

    public record Row(Long id, int arrivalRank, String nickname, String username, String greeting, int typedLength,
                      int drawnLength, int points, int streakDays, String time, boolean deleted) {
    }
}
