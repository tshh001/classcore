ALTER TABLE sys_user
    ADD COLUMN profile_completed_at DATETIME NULL
        COMMENT '用户首次确认完成个人资料的时间。',
    ADD COLUMN profile_last_edit_at DATETIME NULL
        COMMENT '最近一次完成的限额资料修改时间。';

UPDATE sys_user
SET profile_completed_at = COALESCE(updated_at, created_at, CURRENT_TIMESTAMP)
WHERE profile_completed_at IS NULL
  AND name IS NOT NULL
  AND TRIM(name) <> '';
