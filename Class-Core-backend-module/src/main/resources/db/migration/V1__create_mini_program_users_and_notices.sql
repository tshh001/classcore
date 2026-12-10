CREATE TABLE mini_program_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    platform VARCHAR(32) NOT NULL,
    platform_subject VARCHAR(128) NOT NULL,
    union_id VARCHAR(128) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mini_program_user_platform_subject (platform, platform_subject)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student_notice (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    acknowledged_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    KEY idx_student_notice_pending (student_id, acknowledged_at, id),
    CONSTRAINT fk_student_notice_student
        FOREIGN KEY (student_id) REFERENCES mini_program_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
