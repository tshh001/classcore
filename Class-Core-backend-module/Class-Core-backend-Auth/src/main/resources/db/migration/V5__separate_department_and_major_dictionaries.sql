CREATE TABLE IF NOT EXISTS department_dictionary (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    status INT NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_department_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院/院系字典';

CREATE TABLE IF NOT EXISTS major_dictionary (
    id VARCHAR(64) PRIMARY KEY,
    department_id VARCHAR(64) NULL,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(6) NOT NULL,
    course_no CHAR(6) NOT NULL,
    status INT NOT NULL DEFAULT 1,
    sort_order INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_major_code (code),
    UNIQUE KEY uk_major_course_no (course_no),
    UNIQUE KEY uk_major_id_department (id, department_id),
    KEY idx_major_department_status (department_id, status, sort_order),
    CONSTRAINT fk_major_department FOREIGN KEY (department_id)
        REFERENCES department_dictionary(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考研专业字典及其所属学院';

INSERT INTO department_dictionary (id, name, status, sort_order)
SELECT item.id, item.name, item.status, item.sort_order
FROM catalog_item item
WHERE item.kind = 'DEPARTMENT'
  AND NOT EXISTS (SELECT 1 FROM department_dictionary existing WHERE existing.id = item.id);

INSERT INTO major_dictionary (id, name, code, course_no, status, sort_order)
SELECT item.id, item.name, item.code, item.course_no, item.status, item.sort_order
FROM catalog_item item
WHERE item.kind = 'MAJOR'
  AND item.code IS NOT NULL
  AND item.course_no IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM major_dictionary existing WHERE existing.id = item.id);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE()
     AND table_name = 'sys_user' AND column_name = 'department_id') = 0,
    'ALTER TABLE sys_user ADD COLUMN department_id VARCHAR(64) NULL AFTER department',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE()
     AND table_name = 'sys_user' AND column_name = 'major_id') = 0,
    'ALTER TABLE sys_user ADD COLUMN major_id VARCHAR(64) NULL AFTER department_id',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE()
     AND table_name = 'sys_user' AND column_name = 'class_number') = 0,
    'ALTER TABLE sys_user ADD COLUMN class_number VARCHAR(20) NULL AFTER major_id',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

UPDATE sys_user u
JOIN department_dictionary d ON d.name = u.department
SET u.department_id = d.id
WHERE u.department IS NOT NULL AND u.department_id IS NULL;

SET @course_department_fk = (
    SELECT constraint_name
    FROM information_schema.key_column_usage
    WHERE table_schema = DATABASE()
      AND table_name = 'course'
      AND column_name = 'department_id'
      AND referenced_table_name IS NOT NULL
    LIMIT 1
);
SET @ddl = IF(@course_department_fk IS NULL, 'SELECT 1',
    CONCAT('ALTER TABLE course DROP FOREIGN KEY `', @course_department_fk, '`'));
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.key_column_usage
     WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'department_id'
       AND referenced_table_name = 'department_dictionary') = 0,
    'ALTER TABLE course ADD CONSTRAINT fk_course_department_dictionary FOREIGN KEY (department_id) REFERENCES department_dictionary(id)',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'idx_user_department') = 0,
    'ALTER TABLE sys_user ADD KEY idx_user_department (department_id)', 'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'idx_user_major_department') = 0,
    'ALTER TABLE sys_user ADD KEY idx_user_major_department (major_id, department_id)', 'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.key_column_usage
    WHERE table_schema = DATABASE() AND table_name = 'sys_user'
      AND constraint_name = 'fk_user_department_dictionary') = 0,
    'ALTER TABLE sys_user ADD CONSTRAINT fk_user_department_dictionary FOREIGN KEY (department_id) REFERENCES department_dictionary(id)',
    'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF((SELECT COUNT(*) FROM information_schema.key_column_usage
    WHERE table_schema = DATABASE() AND table_name = 'sys_user'
      AND constraint_name = 'fk_user_major_department_dictionary') = 0,
    'ALTER TABLE sys_user ADD CONSTRAINT fk_user_major_department_dictionary FOREIGN KEY (major_id, department_id) REFERENCES major_dictionary(id, department_id)',
    'SELECT 1');
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

DELETE FROM catalog_item WHERE kind IN ('DEPARTMENT', 'MAJOR');

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item'
       AND index_name = 'uk_catalog_kind_code') > 0,
    'ALTER TABLE catalog_item DROP INDEX uk_catalog_kind_code',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item'
       AND index_name = 'uk_catalog_kind_course_no') > 0,
    'ALTER TABLE catalog_item DROP INDEX uk_catalog_kind_course_no',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item'
       AND column_name = 'course_no') > 0,
    'ALTER TABLE catalog_item DROP COLUMN course_no',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item'
       AND column_name = 'code') > 0,
    'ALTER TABLE catalog_item DROP COLUMN code',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;
