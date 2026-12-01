package com.teamcanvas.project;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectMemberRepository
        extends JpaRepository<ProjectMember, ProjectMember.ProjectMemberId> {

	boolean existsByProject_IdAndUser_Id(Long projectId, Long userId);

    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);

    void deleteByProject_IdAndUser_Id(Long projectId, Long userId);

    @Query("""
            select pm from ProjectMember pm
            join fetch pm.user user
            join fetch pm.project project
            where project.id = :projectId
            order by pm.addedAt, user.name
            """)
    List<ProjectMember> findAllByProjectIdWithUser(
            @Param("projectId") Long projectId);

    @Query("""
            select pm.project.id from ProjectMember pm
            where pm.user.id = :userId
              and pm.project.workspace.id = :workspaceId
              and pm.project.status = :status
            order by pm.project.name
            """)
    List<Long> findProjectIdsForUserAndWorkspace(
            @Param("userId") Long userId,
            @Param("workspaceId") Long workspaceId,
            @Param("status") ProjectStatus status);
}