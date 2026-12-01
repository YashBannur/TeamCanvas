package com.teamcanvas.project;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Query("select p from Project p join fetch p.createdBy where p.id = :id")
    Optional<Project> findDetailedById(@Param("id") Long id);

    @Query("""
            select p from Project p
            join fetch p.createdBy
            where p.workspace.id = :workspaceId
              and p.status = :status
              and exists (
                  select pm.project.id from ProjectMember pm
                  where pm.project.id = p.id
                    and pm.user.id = :userId
              )
            order by p.name
            """)
    List<Project> findByWorkspaceAndStatusForMember(
            @Param("workspaceId") Long workspaceId,
            @Param("status") ProjectStatus status,
            @Param("userId") Long userId);
}