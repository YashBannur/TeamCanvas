package com.teamcanvas.activity;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ActivityLogRepository
        extends Repository<ActivityLog, Long> {

    ActivityLog save(ActivityLog activityLog);

    Page<ActivityLog> findByWorkspaceId(
            Long workspaceId, Pageable pageable);

    Page<ActivityLog> findByProjectId(
            Long projectId, Pageable pageable);

    Page<ActivityLog> findByProjectIdAndTargetTypeAndTargetId(
            Long projectId,
            String targetType,
            Long targetId,
            Pageable pageable);

    @Query("""
            select a from ActivityLog a
            where a.workspaceId = :workspaceId
              and (
                  a.projectId is null
                  or exists (
                      select pm.project.id
                      from ProjectMember pm
                      where pm.project.id = a.projectId
                        and pm.user.id = :userId
                  )
              )
            """)
    Page<ActivityLog> findVisibleWorkspaceActivity(
            @Param("workspaceId") Long workspaceId,
            @Param("userId") Long userId,
            Pageable pageable);

    Optional<ActivityLog> findById(Long id);
}