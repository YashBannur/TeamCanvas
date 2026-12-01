CREATE TABLE project_members (
    project_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    added_by BIGINT NULL,
    added_at DATETIME(6) NOT NULL,
    PRIMARY KEY (project_id, user_id),
    CONSTRAINT fk_project_members_project
        FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_members_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_members_added_by
        FOREIGN KEY (added_by) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_project_members_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Preserve existing access by initially listing every current workspace member
-- on each existing project in that workspace.
INSERT INTO project_members (project_id, user_id, added_by, added_at)
SELECT p.id, wm.user_id, p.created_by, CURRENT_TIMESTAMP(6)
FROM projects p
JOIN workspace_members wm ON wm.workspace_id = p.workspace_id;