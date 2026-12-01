package com.teamcanvas.attendance;

import java.time.Instant;
import java.time.LocalDate;

public record AttendanceResponse(
        Long id,
        LocalDate workDate,
        String timeZone,
        Instant checkedInAt,
        Instant checkedOutAt,
        long durationSeconds,
        String summary,
        boolean checkedIn) {

    public static AttendanceResponse from(AttendanceSession session, Instant now) {
        return new AttendanceResponse(
                session.getId(),
                session.getWorkDate(),
                session.getTimeZone(),
                session.getCheckedInAt(),
                session.getCheckedOutAt(),
                session.durationSeconds(now),
                session.getSummary(),
                session.getCheckedOutAt() == null);
    }
}