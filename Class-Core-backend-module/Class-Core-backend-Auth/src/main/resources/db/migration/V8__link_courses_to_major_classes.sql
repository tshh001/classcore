SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE()
     AND table_name = 'course' AND column_name = 'class_id') = 0,
    'ALTER TABLE course ADD COLUMN class_id VARCHAR(64) NULL AFTER major_code',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE()
     AND table_name = 'course' AND index_name = 'idx_course_class') = 0,
    'ALTER TABLE course ADD KEY idx_course_class (class_id)',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.key_column_usage WHERE table_schema = DATABASE()
     AND table_name = 'course' AND constraint_name = 'fk_course_class_dictionary') = 0,
    'ALTER TABLE course ADD CONSTRAINT fk_course_class_dictionary FOREIGN KEY (class_id) REFERENCES major_class_dictionary(id)',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;
