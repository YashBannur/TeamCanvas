package com.teamcanvas.attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceSessionRepository
        extends JpaRepository<AttendanceSession, Long> {

    Optional<AttendanceSession> findByActiveUserId(Long userId);

    Optional<AttendanceSession> findByUser_IdAndWorkDate(Long userId, LocalDate workDate);

    boolean existsByUser_IdAndWorkDate(Long userId, LocalDate workDate);

    List<AttendanceSession> findTop30ByUser_IdOrderByCheckedInAtDesc(Long userId);
}