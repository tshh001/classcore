CREATE TABLE IF NOT EXISTS major_class_dictionary (
    id VARCHAR(64) PRIMARY KEY,
    major_id VARCHAR(64) NOT NULL,
    class_number VARCHAR(20) NOT NULL,
    status INT NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_major_class_number (major_id, class_number),
    UNIQUE KEY uk_major_class_id_major (id, major_id),
    KEY idx_major_class_status (major_id, status, sort_order),
    CONSTRAINT fk_major_class_major FOREIGN KEY (major_id)
        REFERENCES major_dictionary(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专业班级字典';

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE()
     AND table_name = 'sys_user' AND column_name = 'class_id') = 0,
    'ALTER TABLE sys_user ADD COLUMN class_id VARCHAR(64) NULL AFTER major_id',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

INSERT INTO major_class_dictionary (id, major_id, class_number, status, sort_order)
SELECT UUID(), major.id, defaults.class_number, 1, defaults.sort_order
FROM major_dictionary major
CROSS JOIN (
    SELECT '01' AS class_number, 10 AS sort_order
    UNION ALL
    SELECT '02', 20
) defaults
WHERE NOT EXISTS (
    SELECT 1
    FROM major_class_dictionary existing
    WHERE existing.major_id = major.id
      AND existing.class_number = defaults.class_number
);

INSERT INTO major_class_dictionary (id, major_id, class_number, status, sort_order)
SELECT UUID(), users.major_id, users.class_number, 1, 0
FROM (
    SELECT DISTINCT major_id, class_number
    FROM sys_user
    WHERE major_id IS NOT NULL AND class_number IS NOT NULL AND class_number <> ''
) users
WHERE NOT EXISTS (
    SELECT 1
    FROM major_class_dictionary existing
    WHERE existing.major_id = users.major_id
      AND existing.class_number = users.class_number
);

UPDATE sys_user users
JOIN major_class_dictionary class_item
  ON class_item.major_id = users.major_id
 AND class_item.class_number = users.class_number
SET users.class_id = class_item.id
WHERE users.class_id IS NULL
  AND users.major_id IS NOT NULL
  AND users.class_number IS NOT NULL;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'sys_user'
      AND index_name = 'idx_user_class_major') = 0,
    'ALTER TABLE sys_user ADD KEY idx_user_class_major (class_id, major_id)', 'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.key_column_usage
    WHERE table_schema = DATABASE() AND table_name = 'sys_user'
      AND constraint_name = 'fk_user_class_dictionary') = 0,
    'ALTER TABLE sys_user ADD CONSTRAINT fk_user_class_dictionary FOREIGN KEY (class_id) REFERENCES major_class_dictionary(id)',
    'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.key_column_usage
    WHERE table_schema = DATABASE() AND table_name = 'sys_user'
      AND constraint_name = 'fk_user_major_class') = 0,
    'ALTER TABLE sys_user ADD CONSTRAINT fk_user_major_class FOREIGN KEY (class_id, major_id) REFERENCES major_class_dictionary(id, major_id)',
    'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;
