CREATE TABLE IF NOT EXISTS sys_user_identity (
    id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    platform VARCHAR(32) NOT NULL,
    platform_subject VARCHAR(128) NOT NULL,
    union_id VARCHAR(128) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_identity_subject (platform, platform_subject),
    UNIQUE KEY uk_sys_user_identity_user_platform (user_id, platform),
    CONSTRAINT fk_sys_user_identity_user
        FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
