package com.teamcanvas.project;

import com.teamcanvas.activity.ActivityLogWriter;
import com.teamcanvas.common.exception.BadRequestException;
import com.teamcanvas.common.exception.ResourceNotFoundException;
import com.teamcanvas.project.dto.AddProjectMembersRequest;
import com.teamcanvas.project.dto.ProjectMemberResponse;
import com.teamcanvas.security.PermissionService;
import com.teamcanvas.task.Task;
import com.teamcanvas.task.TaskRepository;
import com.teamcanvas.task.TaskSpecifications;
import com.teamcanvas.workspace.WorkspaceMember;
import com.teamcanvas.workspace.WorkspaceMemberRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectMembershipService {

    private static final String PROJECT_NOT_FOUND = "Project not found";

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final PermissionService permissionService;
    private final TaskRepository taskRepository;
    private final ActivityLogWriter activityLogWriter;

    public ProjectMembershipService(
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            PermissionService permissionService,
            TaskRepository taskRepository,
            ActivityLogWriter activityLogWriter) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.permissionService = permissionService;
        this.taskRepository = taskRepository;
        this.activityLogWriter = activityLogWriter;
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> list(Long projectId, Long userId) {
        Project project = findProject(projectId);
        permissionService.requireProjectMember(projectId, userId, PROJECT_NOT_FOUND);
        return getMemberResponses(project);
    }

    @Transactional
    public List<ProjectMemberResponse> add(
            Long projectId, Long actorId, AddProjectMembersRequest request) {
        Project project = findProject(projectId);
        permissionService.requireProjectMember(projectId, actorId, PROJECT_NOT_FOUND);
        WorkspaceMember actor = permissionService.requireAdminOrOwner(
                project.getWorkspace().getId(), actorId, PROJECT_NOT_FOUND);

        for (Long targetUserId : request.userIds().stream().distinct().toList()) {
            WorkspaceMember target = workspaceMemberRepository
                    .findByWorkspaceIdAndUserId(
                            project.getWorkspace().getId(), targetUserId)
                    .orElseThrow(() -> new BadRequestException(
                            "Every project member must belong to this workspace"));

            boolean alreadyMember = projectMemberRepository
                    .existsByProject_IdAndUser_Id(projectId, targetUserId);

            if (!alreadyMember) {
                projectMemberRepository.save(
                        new ProjectMember(project, target.getUser(), actor.getUser()));
            }
        }

        return getMemberResponses(project);
    }

    @Transactional
    public void remove(Long projectId, Long actorId, Long targetUserId) {
        Project project = findProject(projectId);

        permissionService.requireProjectMember(projectId, actorId, PROJECT_NOT_FOUND);
        permissionService.requireAdminOrOwner(
                project.getWorkspace().getId(), actorId, PROJECT_NOT_FOUND);

        if (project.getCreatedBy().getId().equals(targetUserId)) {
            throw new BadRequestException(
                    "The project creator cannot be removed from the project");
        }

        boolean targetIsMember = projectMemberRepository
                .existsByProject_IdAndUser_Id(projectId, targetUserId);

        if (!targetIsMember) {
            throw new ResourceNotFoundException("Project member not found");
        }

        List<Task> assignedTasks = taskRepository.findAll(
                TaskSpecifications.inProject(projectId)
                        .and(TaskSpecifications.assignedTo(targetUserId)));

        for (Task task : assignedTasks) {
            String previousAssignee = task.getAssignee().getName();

            task.setAssignee(null);

            activityLogWriter.record(
                    project.getWorkspace().getId(),
                    projectId,
                    actorId,
                    ActivityLogWriter.TASK_ASSIGNED,
                    "TASK",
                    task.getId(),
                    "assignee: " + previousAssignee
                            + " -> Unassigned (removed from project)");
        }

        if (!assignedTasks.isEmpty()) {
            taskRepository.flush();
        }

        projectMemberRepository.deleteByProject_IdAndUser_Id(projectId, targetUserId);
    }

    private List<ProjectMemberResponse> getMemberResponses(Project project) {
        List<ProjectMemberResponse> result = new ArrayList<>();
        Long workspaceId = project.getWorkspace().getId();

        for (ProjectMember member :
                projectMemberRepository.findAllByProjectIdWithUser(project.getId())) {
            WorkspaceMember workspaceMember =
                    workspaceMemberRepository.findByWorkspaceIdAndUserId(
                            workspaceId, member.getUser().getId()).orElse(null);

            if (workspaceMember != null) {
                result.add(ProjectMemberResponse.from(member, workspaceMember.getRole()));
            }
        }

        return result;
    }

    private Project findProject(Long projectId) {
        return projectRepository.findDetailedById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(PROJECT_NOT_FOUND));
    }
}