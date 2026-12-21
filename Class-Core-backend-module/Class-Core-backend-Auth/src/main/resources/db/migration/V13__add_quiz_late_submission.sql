ALTER TABLE quiz
    ADD COLUMN allow_late_submission BOOLEAN NOT NULL DEFAULT FALSE
        COMMENT '教师是否允许学生在截止后或结束后补交作答'
        AFTER ai_enabled;
