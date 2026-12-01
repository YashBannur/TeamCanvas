package com.teamcanvas.attendance;

import java.time.Instant;
import java.time.LocalDate;
import com.teamcanvas.user.User;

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

    /** One workspace member's attendance state for a selected work date. */
    public record TeamMember(
            Long userId,
            String name,
            String email,
            LocalDate workDate,
            String timeZone,
            Instant checkedInAt,
            Instant checkedOutAt,
            long durationSeconds,
            String summary,
            String status) {

        public static TeamMember from(User user, AttendanceSession session,
                                      LocalDate workDate, Instant now) {
            if (session == null) {
                return new TeamMember(user.getId(), user.getName(), user.getEmail(),
                        workDate, null, null, null, 0, null, "Not started");
            }

            boolean active = session.getCheckedOutAt() == null;
            return new TeamMember(user.getId(), user.getName(), user.getEmail(),
                    session.getWorkDate(), session.getTimeZone(), session.getCheckedInAt(),
                    session.getCheckedOutAt(), session.durationSeconds(now),
                    session.getSummary(), active ? "Active" : "Finished");
        }
    }
}
