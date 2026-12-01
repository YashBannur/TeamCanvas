package com.teamcanvas.project;

import com.teamcanvas.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "project_members")
@IdClass(ProjectMember.ProjectMemberId.class)
public class ProjectMember {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "added_by")
    private User addedBy;

    @Column(name = "added_at", nullable = false, updatable = false)
    private Instant addedAt;

    protected ProjectMember() {
    }

    public ProjectMember(Project project, User user, User addedBy) {
        this.project = project;
        this.user = user;
        this.addedBy = addedBy;
    }

    @PrePersist
    void onCreate() {
        if (addedAt == null) {
            addedAt = Instant.now();
        }
    }

    public Project getProject() {
        return project;
    }

    public User getUser() {
        return user;
    }

    public User getAddedBy() {
        return addedBy;
    }

    public Instant getAddedAt() {
        return addedAt;
    }

    public static class ProjectMemberId implements Serializable {
        private Long project;
        private Long user;

        public ProjectMemberId() {
        }

        public ProjectMemberId(Long project, Long user) {
            this.project = project;
            this.user = user;
        }

        public Long getProject() {
            return project;
        }

        public Long getUser() {
            return user;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof ProjectMemberId that)) return false;
            return Objects.equals(project, that.project)
                    && Objects.equals(user, that.user);
        }

        @Override
        public int hashCode() {
            return Objects.hash(project, user);
        }
    }
}