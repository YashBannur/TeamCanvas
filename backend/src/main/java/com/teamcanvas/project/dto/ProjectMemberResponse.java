package com.teamcanvas.project.dto;

import com.teamcanvas.project.ProjectMember;
import com.teamcanvas.workspace.WorkspaceRole;
import java.time.Instant;

public record ProjectMemberResponse(
        Long userId,
        String name,
        String email,
        WorkspaceRole role,
        Instant addedAt) {

    public static ProjectMemberResponse from(
            ProjectMember member, WorkspaceRole role) {
        return new ProjectMemberResponse(
                member.getUser().getId(),
                member.getUser().getName(),
                member.getUser().getEmail(),
                role,
                member.getAddedAt());
    }
}