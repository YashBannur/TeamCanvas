CREATE TABLE attendance_sessions (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    user_id        BIGINT       NOT NULL,
    active_user_id BIGINT       NULL,
    work_date      DATE         NOT NULL,
    time_zone      VARCHAR(80)  NOT NULL,
    checked_in_at  DATETIME(6)  NOT NULL,
    checked_out_at DATETIME(6)  NULL,
    summary        VARCHAR(2000) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_attendance_user_work_date
        UNIQUE (user_id, work_date),
    CONSTRAINT uk_attendance_active_user
        UNIQUE (active_user_id),
    CONSTRAINT fk_attendance_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_attendance_active_user
        FOREIGN KEY (active_user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_attendance_user_checked_in (user_id, checked_in_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;