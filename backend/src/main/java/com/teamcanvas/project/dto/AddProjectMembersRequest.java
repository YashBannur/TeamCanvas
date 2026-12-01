package com.teamcanvas.project.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AddProjectMembersRequest(
        @NotEmpty List<@NotNull Long> userIds) {
}