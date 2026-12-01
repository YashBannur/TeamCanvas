package com.teamcanvas.project;

import com.teamcanvas.project.dto.AddProjectMembersRequest;
import com.teamcanvas.project.dto.ProjectMemberResponse;
import com.teamcanvas.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
public class ProjectMembershipController {

    private final ProjectMembershipService membershipService;

    public ProjectMembershipController(ProjectMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping
    public List<ProjectMemberResponse> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId) {
        return membershipService.list(projectId, principal.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<ProjectMemberResponse> add(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId,
            @Valid @RequestBody AddProjectMembersRequest request) {
        return membershipService.add(projectId, principal.getId(), request);
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long projectId,
            @PathVariable Long userId) {
        membershipService.remove(projectId, principal.getId(), userId);
    }
}