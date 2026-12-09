-- MySQL 8.0. No data or existing tables are modified by this script.
CREATE TABLE sys_user (
    id VARCHAR(64) PRIMARY KEY,
    account VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    name VARCHAR(100) NOT NULL,
    status INT NOT NULL DEFAULT 1,
    department VARCHAR(100), title VARCHAR(100), class_name VARCHAR(100), contact VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_role (
    id VARCHAR(64) PRIMARY KEY, code VARCHAR(100) NOT NULL UNIQUE, name VARCHAR(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE sys_permission (
    id VARCHAR(64) PRIMARY KEY, code VARCHAR(150) NOT NULL UNIQUE, name VARCHAR(100) NOT NULL,
    type VARCHAR(32) NOT NULL, parent_id VARCHAR(64), path VARCHAR(255),
    FOREIGN KEY (parent_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE sys_user_role (
    user_id VARCHAR(64) NOT NULL, role_id VARCHAR(64) NOT NULL, PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id), FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE sys_role_permission (
    role_id VARCHAR(64) NOT NULL, permission_id VARCHAR(64) NOT NULL, PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id), FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE catalog_item (
    id VARCHAR(64) PRIMARY KEY, kind VARCHAR(32) NOT NULL, name VARCHAR(100) NOT NULL,
    status INT NOT NULL DEFAULT 1, sort_order INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_catalog_kind_name (kind, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE course (
    id VARCHAR(64) PRIMARY KEY, name VARCHAR(200) NOT NULL, semester VARCHAR(50) NOT NULL,
    department_id VARCHAR(64), category_id VARCHAR(64), assessment_method VARCHAR(100),
    teacher_id VARCHAR(64) NOT NULL, status VARCHAR(32) NOT NULL, join_code VARCHAR(100) UNIQUE,
    review_reason TEXT, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (teacher_id) REFERENCES sys_user(id),
    FOREIGN KEY (department_id) REFERENCES catalog_item(id),
    FOREIGN KEY (category_id) REFERENCES catalog_item(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE course_member (
    course_id VARCHAR(64) NOT NULL, user_id VARCHAR(64) NOT NULL, status VARCHAR(32) NOT NULL,
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (course_id, user_id),
    FOREIGN KEY (course_id) REFERENCES course(id), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE course_join_application (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64) NOT NULL, user_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL, reason TEXT, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at DATETIME, reviewer_id VARCHAR(64),
    KEY idx_join_course_status (course_id, status), KEY idx_join_user (user_id),
    FOREIGN KEY (course_id) REFERENCES course(id), FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (reviewer_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE discussion (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64) NOT NULL, title VARCHAR(200) NOT NULL,
    requirement TEXT, anonymous_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    starts_at DATETIME, ends_at DATETIME, status VARCHAR(32) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_discussion_course (course_id), FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE discussion_post (
    id VARCHAR(64) PRIMARY KEY, discussion_id VARCHAR(64) NOT NULL, parent_id VARCHAR(64),
    user_id VARCHAR(64) NOT NULL, content TEXT NOT NULL, anonymous BOOLEAN NOT NULL DEFAULT FALSE,
    pinned BOOLEAN NOT NULL DEFAULT FALSE, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_post_discussion (discussion_id), FOREIGN KEY (discussion_id) REFERENCES discussion(id),
    FOREIGN KEY (parent_id) REFERENCES discussion_post(id), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE discussion_post_like (
    post_id VARCHAR(64) NOT NULL, user_id VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (post_id, user_id),
    FOREIGN KEY (post_id) REFERENCES discussion_post(id), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE content_report (
    id VARCHAR(64) PRIMARY KEY, reporter_id VARCHAR(64) NOT NULL, target_type VARCHAR(32) NOT NULL,
    target_id VARCHAR(64) NOT NULL, reason TEXT NOT NULL, status VARCHAR(32) NOT NULL,
    context TEXT, resolution_action VARCHAR(32), resolution_reason TEXT, resolver_id VARCHAR(64),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, resolved_at DATETIME,
    KEY idx_report_target (target_type, target_id), FOREIGN KEY (reporter_id) REFERENCES sys_user(id),
    FOREIGN KEY (resolver_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE knowledge_point (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64) NOT NULL, name VARCHAR(200) NOT NULL,
    parent_id VARCHAR(64), FOREIGN KEY (course_id) REFERENCES course(id),
    FOREIGN KEY (parent_id) REFERENCES knowledge_point(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE question (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64), owner_id VARCHAR(64) NOT NULL,
    scope VARCHAR(32) NOT NULL, type VARCHAR(32) NOT NULL, stem TEXT NOT NULL,
    answer JSON NOT NULL, analysis TEXT, review_status VARCHAR(32) NOT NULL, review_reason TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES course(id), FOREIGN KEY (owner_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE question_option (
    id VARCHAR(64) PRIMARY KEY, question_id VARCHAR(64) NOT NULL, content TEXT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0, FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE question_knowledge_point (
    question_id VARCHAR(64) NOT NULL, knowledge_point_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (question_id, knowledge_point_id),
    FOREIGN KEY (question_id) REFERENCES question(id), FOREIGN KEY (knowledge_point_id) REFERENCES knowledge_point(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paper (
    id VARCHAR(64) PRIMARY KEY, owner_id VARCHAR(64) NOT NULL, name VARCHAR(200) NOT NULL,
    status VARCHAR(32) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paper_question (
    paper_id VARCHAR(64) NOT NULL, question_id VARCHAR(64) NOT NULL,
    score DECIMAL(10,2) NOT NULL, sort_order INT NOT NULL DEFAULT 0, PRIMARY KEY (paper_id, question_id),
    FOREIGN KEY (paper_id) REFERENCES paper(id), FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE quiz (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64) NOT NULL, paper_id VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL, starts_at DATETIME, ends_at DATETIME, duration_minutes INT,
    max_attempts INT, status VARCHAR(32) NOT NULL, results_published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES course(id), FOREIGN KEY (paper_id) REFERENCES paper(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE quiz_question (
    id VARCHAR(64) PRIMARY KEY, quiz_id VARCHAR(64) NOT NULL, question_id VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL, stem TEXT NOT NULL, options_snapshot JSON,
    answer_snapshot JSON NOT NULL, analysis_snapshot TEXT, knowledge_points_snapshot JSON,
    score DECIMAL(10,2) NOT NULL, sort_order INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_quiz_question (quiz_id, question_id),
    FOREIGN KEY (quiz_id) REFERENCES quiz(id), FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE quiz_attempt (
    id VARCHAR(64) PRIMARY KEY, quiz_id VARCHAR(64) NOT NULL, user_id VARCHAR(64) NOT NULL,
    attempt_no INT NOT NULL, started_at DATETIME NOT NULL, deadline_at DATETIME NOT NULL,
    status VARCHAR(32) NOT NULL, submitted_at DATETIME, objective_score DECIMAL(10,2),
    total_score DECIMAL(10,2), UNIQUE KEY uk_attempt (quiz_id, user_id, attempt_no),
    FOREIGN KEY (quiz_id) REFERENCES quiz(id), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE quiz_attempt_answer (
    attempt_id VARCHAR(64) NOT NULL, quiz_question_id VARCHAR(64) NOT NULL,
    answer JSON, score DECIMAL(10,2), grading_status VARCHAR(32), comment TEXT, saved_at DATETIME,
    PRIMARY KEY (attempt_id, quiz_question_id),
    FOREIGN KEY (attempt_id) REFERENCES quiz_attempt(id), FOREIGN KEY (quiz_question_id) REFERENCES quiz_question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE vote (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64) NOT NULL, title VARCHAR(200) NOT NULL,
    selection_mode VARCHAR(32) NOT NULL, starts_at DATETIME, ends_at DATETIME,
    status VARCHAR(32) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE vote_option (
    id VARCHAR(64) PRIMARY KEY, vote_id VARCHAR(64) NOT NULL, content TEXT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0, FOREIGN KEY (vote_id) REFERENCES vote(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE vote_ballot (
    id VARCHAR(64) PRIMARY KEY, vote_id VARCHAR(64) NOT NULL, user_id VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, UNIQUE KEY uk_vote_ballot (vote_id, user_id),
    FOREIGN KEY (vote_id) REFERENCES vote(id), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE vote_ballot_option (
    ballot_id VARCHAR(64) NOT NULL, option_id VARCHAR(64) NOT NULL, PRIMARY KEY (ballot_id, option_id),
    FOREIGN KEY (ballot_id) REFERENCES vote_ballot(id), FOREIGN KEY (option_id) REFERENCES vote_option(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE material (
    id VARCHAR(64) PRIMARY KEY, course_id VARCHAR(64) NOT NULL, name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(500) NOT NULL, size BIGINT NOT NULL, content_type VARCHAR(255),
    visibility VARCHAR(32) NOT NULL, downloadable BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE material_download (
    id VARCHAR(64) PRIMARY KEY, material_id VARCHAR(64) NOT NULL, user_id VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (material_id) REFERENCES material(id), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE notification (
    id VARCHAR(64) PRIMARY KEY, user_id VARCHAR(64) NOT NULL, type VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL, content TEXT, target_url VARCHAR(500), is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_notification_user_read (user_id, is_read), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE announcement (
    id VARCHAR(64) PRIMARY KEY, title VARCHAR(200) NOT NULL, content TEXT NOT NULL, type VARCHAR(32) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE, starts_at DATETIME, ends_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE feedback (
    id VARCHAR(64) PRIMARY KEY, submitter_id VARCHAR(64) NOT NULL, category VARCHAR(100) NOT NULL,
    content TEXT NOT NULL, status VARCHAR(32) NOT NULL, reply TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (submitter_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE system_setting (
    setting_key VARCHAR(100) PRIMARY KEY, setting_value JSON NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE backup (
    id VARCHAR(64) PRIMARY KEY, status VARCHAR(32) NOT NULL, storage_key VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, completed_at DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE system_operation (
    id VARCHAR(64) PRIMARY KEY, type VARCHAR(32) NOT NULL, status VARCHAR(32) NOT NULL, message TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, completed_at DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE audit_log (
    id VARCHAR(64) PRIMARY KEY, user_id VARCHAR(64), type VARCHAR(100) NOT NULL, target_type VARCHAR(32),
    target_id VARCHAR(64), result VARCHAR(32) NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_audit_user_time (user_id, created_at), FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
