package com.teamcanvas.attendance;

import com.teamcanvas.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse checkIn(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CheckInRequest request) {
        return attendanceService.checkIn(principal.getId(), request);
    }

    @PostMapping("/check-out")
    public AttendanceResponse checkOut(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CheckOutRequest request) {
        return attendanceService.checkOut(principal.getId(), request);
    }

    @GetMapping("/current")
    public AttendanceResponse current(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "UTC") String timeZone) {
        return attendanceService.current(principal.getId(), timeZone);
    }

    @GetMapping("/history")
    public List<AttendanceResponse> history(
            @AuthenticationPrincipal UserPrincipal principal) {
        return attendanceService.history(principal.getId());
    }

    @GetMapping("/workspaces/{workspaceId}")
    public List<AttendanceResponse.TeamMember> workspaceAttendance(
            @AuthenticationPrincipal UserPrincipal principal,
            @org.springframework.web.bind.annotation.PathVariable Long workspaceId,
            @RequestParam LocalDate date) {
        return attendanceService.workspaceAttendance(
                workspaceId, principal.getId(), date);
    }
}
