package com.teamcanvas.attendance;

import com.teamcanvas.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "attendance_sessions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_attendance_user_work_date",
                        columnNames = {"user_id", "work_date"}),
                @UniqueConstraint(
                        name = "uk_attendance_active_user",
                        columnNames = {"active_user_id"})
        })
public class AttendanceSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    /**
     * This is the user's ID while the shift is open and null after checkout.
     * The unique database constraint prevents two simultaneous open shifts.
     */
    @Column(name = "active_user_id", unique = true)
    private Long activeUserId;

    @Column(name = "work_date", nullable = false, updatable = false)
    private LocalDate workDate;

    @Column(name = "time_zone", nullable = false, length = 80, updatable = false)
    private String timeZone;

    @Column(name = "checked_in_at", nullable = false, updatable = false)
    private Instant checkedInAt;

    @Column(name = "checked_out_at")
    private Instant checkedOutAt;

    @Column(length = 2000)
    private String summary;

    protected AttendanceSession() {
    }

    public AttendanceSession(User user, LocalDate workDate, String timeZone, Instant checkedInAt) {
        this.user = user;
        this.activeUserId = user.getId();
        this.workDate = workDate;
        this.timeZone = timeZone;
        this.checkedInAt = checkedInAt;
    }

    public void checkOut(Instant checkedOutAt, String summary) {
        if (this.checkedOutAt != null) {
            throw new IllegalStateException("This attendance session is already checked out");
        }

        this.checkedOutAt = checkedOutAt;
        this.summary = summary;
        this.activeUserId = null;
    }

    public long durationSeconds(Instant now) {
        Instant end = checkedOutAt == null ? now : checkedOutAt;
        return Math.max(0, Duration.between(checkedInAt, end).getSeconds());
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Long getActiveUserId() {
        return activeUserId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public Instant getCheckedInAt() {
        return checkedInAt;
    }

    public Instant getCheckedOutAt() {
        return checkedOutAt;
    }

    public String getSummary() {
        return summary;
    }
}