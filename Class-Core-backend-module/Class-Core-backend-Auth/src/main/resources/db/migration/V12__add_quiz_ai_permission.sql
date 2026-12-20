ALTER TABLE quiz
    ADD COLUMN ai_enabled BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT '教师是否允许学生在该测验作答期间使用 AI 辅助'
        AFTER results_published;
