CREATE TABLE grade_correction_request (
    id VARCHAR(64) PRIMARY KEY,
    quiz_id VARCHAR(64) NOT NULL,
    attempt_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    teacher_id VARCHAR(64) NOT NULL,
    requested_by_admin_id VARCHAR(64) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_by_teacher_id VARCHAR(64) NULL,
    completed_at DATETIME NULL,
    KEY idx_grade_correction_teacher_status (teacher_id, status, created_at),
    KEY idx_grade_correction_attempt_status (attempt_id, status)
);

CREATE TABLE grade_correction_item (
    id VARCHAR(64) PRIMARY KEY,
    request_id VARCHAR(64) NOT NULL,
    question_id VARCHAR(64) NOT NULL,
    old_score DECIMAL(10,2) NULL,
    old_comment TEXT NULL,
    new_score DECIMAL(10,2) NOT NULL,
    new_comment TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_grade_correction_item_request (request_id, created_at)
);
