package com.teamcanvas.dashboard;

import com.teamcanvas.project.Project;
import com.teamcanvas.project.ProjectStatus;
import com.teamcanvas.task.Task;
import com.teamcanvas.task.TaskStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public record TaskCounts(long open, long dueSoon, long overdue) {
    }

    public List<Long> findWorkspaceIds(Long userId) {
        return entityManager.createQuery(
                        "select m.workspace.id from WorkspaceMember m "
                                + "where m.user.id = :userId",
                        Long.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    /**
     * Returns only projects where the user is listed and still belongs
     * to that project's workspace.
     */
    public List<Long> findProjectIds(Long userId) {
        return entityManager.createQuery("""
                        select distinct pm.project.id
                        from ProjectMember pm
                        where pm.user.id = :userId
                          and exists (
                              select wm.id
                              from WorkspaceMember wm
                              where wm.user.id = :userId
                                and wm.workspace.id = pm.project.workspace.id
                          )
                        """, Long.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    public long countActiveProjects(List<Long> projectIds) {
        return entityManager.createQuery(
                        "select count(p) from Project p "
                                + "where p.id in :projectIds "
                                + "and p.status = :active",
                        Long.class)
                .setParameter("projectIds", projectIds)
                .setParameter("active", ProjectStatus.ACTIVE)
                .getSingleResult();
    }

    public TaskCounts countMyOpenTasks(
            Long userId,
            List<Long> projectIds,
            LocalDate today,
            LocalDate soonEnd) {
        Object[] row = entityManager.createQuery(
                        "select count(t), "
                                + "sum(case when t.dueDate >= :today "
                                + "and t.dueDate <= :soonEnd then 1 else 0 end), "
                                + "sum(case when t.dueDate < :today "
                                + "then 1 else 0 end) "
                                + "from Task t "
                                + "where t.assignee.id = :userId "
                                + "and t.status <> :done "
                                + "and t.project.status = :active "
                                + "and t.project.id in :projectIds",
                        Object[].class)
                .setParameter("today", today)
                .setParameter("soonEnd", soonEnd)
                .setParameter("userId", userId)
                .setParameter("done", TaskStatus.DONE)
                .setParameter("active", ProjectStatus.ACTIVE)
                .setParameter("projectIds", projectIds)
                .getSingleResult();

        return new TaskCounts(
                toLong(row[0]),
                toLong(row[1]),
                toLong(row[2]));
    }

    public List<Task> findMyOpenTasks(
            Long userId, List<Long> projectIds, int limit) {
        return entityManager.createQuery(
                        "select t from Task t "
                                + "join fetch t.project p "
                                + "join fetch p.workspace "
                                + "join fetch t.assignee "
                                + "where t.assignee.id = :userId "
                                + "and t.status <> :done "
                                + "and p.status = :active "
                                + "and p.id in :projectIds "
                                + "order by case when t.dueDate is null "
                                + "then 1 else 0 end, t.dueDate asc, t.id asc",
                        Task.class)
                .setParameter("userId", userId)
                .setParameter("done", TaskStatus.DONE)
                .setParameter("active", ProjectStatus.ACTIVE)
                .setParameter("projectIds", projectIds)
                .setMaxResults(limit)
                .getResultList();
    }

    public List<Project> findRecentActiveProjects(
            List<Long> projectIds, int limit) {
        return entityManager.createQuery(
                        "select p from Project p "
                                + "join fetch p.createdBy "
                                + "where p.id in :projectIds "
                                + "and p.status = :active "
                                + "order by p.updatedAt desc, p.id desc",
                        Project.class)
                .setParameter("projectIds", projectIds)
                .setParameter("active", ProjectStatus.ACTIVE)
                .setMaxResults(limit)
                .getResultList();
    }

    public List<Task> findRecentTasks(
            List<Long> projectIds, int limit) {
        return entityManager.createQuery(
                        "select t from Task t "
                                + "join fetch t.project p "
                                + "join fetch p.workspace "
                                + "left join fetch t.assignee "
                                + "where p.id in :projectIds "
                                + "order by t.updatedAt desc, t.id desc",
                        Task.class)
                .setParameter("projectIds", projectIds)
                .setMaxResults(limit)
                .getResultList();
    }

    private static long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}