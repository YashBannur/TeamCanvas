package com.teamcanvas.attendance;

import com.teamcanvas.common.exception.BadRequestException;
import com.teamcanvas.common.exception.ConflictException;
import com.teamcanvas.common.exception.ResourceNotFoundException;
import com.teamcanvas.security.PermissionService;
import com.teamcanvas.user.User;
import com.teamcanvas.user.UserRepository;
import com.teamcanvas.workspace.WorkspaceMember;
import com.teamcanvas.workspace.WorkspaceMemberRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {

    private final AttendanceSessionRepository attendanceRepository;
    private final UserRepository userRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final PermissionService permissionService;

    public AttendanceService(
            AttendanceSessionRepository attendanceRepository,
            UserRepository userRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            PermissionService permissionService) {
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.permissionService = permissionService;
    }

    @Transactional
    public AttendanceResponse checkIn(Long userId, CheckInRequest request) {
        ZoneId zone = parseZone(request.timeZone());
        Instant now = Instant.now();
        LocalDate workDate = LocalDate.ofInstant(now, zone);

        if (attendanceRepository.findByActiveUserId(userId).isPresent()) {
            throw new ConflictException("You are already checked in");
        }

        if (attendanceRepository.existsByUser_IdAndWorkDate(userId, workDate)) {
            throw new ConflictException("You have already checked in today");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        try {
            AttendanceSession session = attendanceRepository.saveAndFlush(
                    new AttendanceSession(user, workDate, zone.getId(), now));
            return AttendanceResponse.from(session, now);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException(
                    "An attendance session already exists for you today");
        }
    }

    @Transactional
    public AttendanceResponse checkOut(Long userId, CheckOutRequest request) {
        String summary = request.summary().trim();
        if (summary.isEmpty()) {
            throw new BadRequestException("Please add a summary before checking out");
        }

        AttendanceSession session = attendanceRepository.findByActiveUserId(userId)
                .orElseThrow(() ->
                        new ConflictException("You do not have an open attendance session"));

        Instant now = Instant.now();
        session.checkOut(now, summary);
        attendanceRepository.flush();

        return AttendanceResponse.from(session, now);
    }

    @Transactional(readOnly = true)
    public AttendanceResponse current(Long userId, String timeZone) {
        ZoneId zone = parseZone(timeZone);
        LocalDate today = LocalDate.now(zone);
        Instant now = Instant.now();

        Optional<AttendanceSession> session = attendanceRepository
                .findByActiveUserId(userId)
                .or(() -> attendanceRepository.findByUser_IdAndWorkDate(userId, today));

        return session.map(value -> AttendanceResponse.from(value, now)).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> history(Long userId) {
        Instant now = Instant.now();
        return attendanceRepository
                .findTop30ByUser_IdOrderByCheckedInAtDesc(userId)
                .stream()
                .map(session -> AttendanceResponse.from(session, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse.TeamMember> workspaceAttendance(
            Long workspaceId, Long actorId, LocalDate workDate) {
        permissionService.requireAdminOrOwner(workspaceId, actorId);

        List<WorkspaceMember> members =
                workspaceMemberRepository.findAllByWorkspaceIdWithUser(workspaceId);
        List<Long> userIds = members.stream()
                .map(member -> member.getUser().getId())
                .toList();

        Map<Long, AttendanceSession> sessionsByUser = userIds.isEmpty()
                ? Map.of()
                : attendanceRepository.findByWorkDateAndUser_IdIn(workDate, userIds)
                        .stream()
                        .collect(Collectors.toMap(
                                session -> session.getUser().getId(),
                                Function.identity()));

        Instant now = Instant.now();
        return members.stream()
                .map(member -> AttendanceResponse.TeamMember.from(
                        member.getUser(), sessionsByUser.get(member.getUser().getId()),
                        workDate, now))
                .toList();
    }

    private ZoneId parseZone(String value) {
        try {
            return ZoneId.of(value);
        } catch (DateTimeException | NullPointerException exception) {
            throw new BadRequestException("A valid time zone is required");
        }
    }
}
