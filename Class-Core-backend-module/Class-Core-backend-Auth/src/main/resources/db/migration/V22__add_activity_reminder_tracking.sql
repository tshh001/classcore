CREATE TABLE IF NOT EXISTS activity_reminder (
    id VARCHAR(64) PRIMARY KEY,
    activity_type VARCHAR(32) NOT NULL,
    activity_id VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL,
    UNIQUE KEY uk_activity_reminder (activity_type, activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已发送的活动开始提醒，防止重复通知。';
