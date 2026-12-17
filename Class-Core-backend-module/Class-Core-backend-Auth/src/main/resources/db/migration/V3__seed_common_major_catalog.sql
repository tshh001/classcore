SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item' AND column_name = 'code') = 0,
    'ALTER TABLE catalog_item ADD COLUMN code VARCHAR(6) NULL AFTER name',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item' AND column_name = 'course_no') = 0,
    'ALTER TABLE catalog_item ADD COLUMN course_no CHAR(6) NULL AFTER code',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'course_no') = 0,
    'ALTER TABLE course ADD COLUMN course_no CHAR(6) NULL AFTER name',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'course' AND column_name = 'major_code') = 0,
    'ALTER TABLE course ADD COLUMN major_code VARCHAR(6) NULL AFTER course_no',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item'
       AND index_name = 'uk_catalog_kind_code') = 0,
    'ALTER TABLE catalog_item ADD UNIQUE KEY uk_catalog_kind_code (kind, code)',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'catalog_item'
       AND index_name = 'uk_catalog_kind_course_no') = 0,
    'ALTER TABLE catalog_item ADD UNIQUE KEY uk_catalog_kind_course_no (kind, course_no)',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics
     WHERE table_schema = DATABASE() AND table_name = 'course'
       AND index_name = 'idx_course_course_no') = 0,
    'ALTER TABLE course ADD KEY idx_course_course_no (course_no)',
    'SELECT 1'
);
PREPARE classcore_stmt FROM @ddl;
EXECUTE classcore_stmt;
DEALLOCATE PREPARE classcore_stmt;

INSERT INTO catalog_item (id, kind, name, code, course_no, status, sort_order)
SELECT UUID(), 'MAJOR', majors.name, majors.code, CONCAT(majors.code, '00'), 1, majors.sort_order
FROM (
    SELECT '哲学' AS name, '0101' AS code, 10 AS sort_order UNION ALL
    SELECT '理论经济学', '0201', 20 UNION ALL
    SELECT '应用经济学', '0202', 21 UNION ALL
    SELECT '金融', '0251', 22 UNION ALL
    SELECT '应用统计', '0252', 23 UNION ALL
    SELECT '国际商务', '0254', 24 UNION ALL
    SELECT '保险', '0255', 25 UNION ALL
    SELECT '数字经济', '0258', 26 UNION ALL
    SELECT '法学', '0301', 30 UNION ALL
    SELECT '政治学', '0302', 31 UNION ALL
    SELECT '社会学', '0303', 32 UNION ALL
    SELECT '马克思主义理论', '0305', 33 UNION ALL
    SELECT '法律', '0351', 34 UNION ALL
    SELECT '社会工作', '0352', 35 UNION ALL
    SELECT '教育学', '0401', 40 UNION ALL
    SELECT '心理学', '0402', 41 UNION ALL
    SELECT '体育学', '0403', 42 UNION ALL
    SELECT '教育', '0451', 43 UNION ALL
    SELECT '体育', '0452', 44 UNION ALL
    SELECT '国际中文教育', '0453', 45 UNION ALL
    SELECT '应用心理', '0454', 46 UNION ALL
    SELECT '中国语言文学', '0501', 50 UNION ALL
    SELECT '外国语言文学', '0502', 51 UNION ALL
    SELECT '新闻传播学', '0503', 52 UNION ALL
    SELECT '翻译', '0551', 53 UNION ALL
    SELECT '新闻与传播', '0552', 54 UNION ALL
    SELECT '出版', '0553', 55 UNION ALL
    SELECT '中国史', '0602', 60 UNION ALL
    SELECT '世界史', '0603', 61 UNION ALL
    SELECT '博物馆', '0651', 62 UNION ALL
    SELECT '数学', '0701', 70 UNION ALL
    SELECT '物理学', '0702', 71 UNION ALL
    SELECT '化学', '0703', 72 UNION ALL
    SELECT '地理学', '0705', 73 UNION ALL
    SELECT '生物学', '0710', 74 UNION ALL
    SELECT '生态学', '0713', 75 UNION ALL
    SELECT '统计学', '0714', 76 UNION ALL
    SELECT '机械工程', '0802', 80 UNION ALL
    SELECT '仪器科学与技术', '0804', 81 UNION ALL
    SELECT '材料科学与工程', '0805', 82 UNION ALL
    SELECT '电气工程', '0808', 83 UNION ALL
    SELECT '电子科学与技术', '0809', 84 UNION ALL
    SELECT '信息与通信工程', '0810', 85 UNION ALL
    SELECT '控制科学与工程', '0811', 86 UNION ALL
    SELECT '计算机科学与技术', '0812', 87 UNION ALL
    SELECT '建筑学', '0813', 88 UNION ALL
    SELECT '土木工程', '0814', 89 UNION ALL
    SELECT '水利工程', '0815', 90 UNION ALL
    SELECT '化学工程与技术', '0817', 91 UNION ALL
    SELECT '交通运输工程', '0823', 92 UNION ALL
    SELECT '环境科学与工程', '0830', 93 UNION ALL
    SELECT '食品科学与工程', '0832', 94 UNION ALL
    SELECT '软件工程', '0835', 95 UNION ALL
    SELECT '网络空间安全', '0839', 96 UNION ALL
    SELECT '建筑', '0851', 97 UNION ALL
    SELECT '城乡规划', '0853', 98 UNION ALL
    SELECT '电子信息', '0854', 99 UNION ALL
    SELECT '机械', '0855', 100 UNION ALL
    SELECT '材料与化工', '0856', 101 UNION ALL
    SELECT '资源与环境', '0857', 102 UNION ALL
    SELECT '能源动力', '0858', 103 UNION ALL
    SELECT '土木水利', '0859', 104 UNION ALL
    SELECT '生物与医药', '0860', 105 UNION ALL
    SELECT '交通运输', '0861', 106 UNION ALL
    SELECT '作物学', '0901', 110 UNION ALL
    SELECT '园艺学', '0902', 111 UNION ALL
    SELECT '农业资源与环境', '0903', 112 UNION ALL
    SELECT '植物保护', '0904', 113 UNION ALL
    SELECT '畜牧学', '0905', 114 UNION ALL
    SELECT '兽医学', '0906', 115 UNION ALL
    SELECT '林学', '0907', 116 UNION ALL
    SELECT '水产', '0908', 117 UNION ALL
    SELECT '草学', '0909', 118 UNION ALL
    SELECT '农业', '0951', 119 UNION ALL
    SELECT '兽医', '0952', 120 UNION ALL
    SELECT '风景园林', '0953', 121 UNION ALL
    SELECT '林业', '0954', 122 UNION ALL
    SELECT '临床医学', '1002', 130 UNION ALL
    SELECT '口腔医学', '1003', 131 UNION ALL
    SELECT '公共卫生与预防医学', '1004', 132 UNION ALL
    SELECT '中医学', '1005', 133 UNION ALL
    SELECT '中西医结合', '1006', 134 UNION ALL
    SELECT '药学', '1007', 135 UNION ALL
    SELECT '护理学', '1011', 136 UNION ALL
    SELECT '临床医学（专业学位）', '1051', 137 UNION ALL
    SELECT '口腔（专业学位）', '1052', 138 UNION ALL
    SELECT '公共卫生', '1053', 139 UNION ALL
    SELECT '护理（专业学位）', '1054', 140 UNION ALL
    SELECT '药学（专业学位）', '1055', 141 UNION ALL
    SELECT '中药', '1056', 142 UNION ALL
    SELECT '中医（专业学位）', '1057', 143 UNION ALL
    SELECT '医学技术', '1058', 144 UNION ALL
    SELECT '管理科学与工程', '1201', 150 UNION ALL
    SELECT '工商管理学', '1202', 151 UNION ALL
    SELECT '公共管理学', '1204', 152 UNION ALL
    SELECT '信息资源管理', '1205', 153 UNION ALL
    SELECT '工商管理', '1251', 154 UNION ALL
    SELECT '公共管理', '1252', 155 UNION ALL
    SELECT '会计', '1253', 156 UNION ALL
    SELECT '旅游管理', '1254', 157 UNION ALL
    SELECT '图书情报', '1255', 158 UNION ALL
    SELECT '工程管理', '1256', 159 UNION ALL
    SELECT '艺术学', '1301', 170 UNION ALL
    SELECT '音乐', '1352', 171 UNION ALL
    SELECT '舞蹈', '1353', 172 UNION ALL
    SELECT '戏剧与影视', '1354', 173 UNION ALL
    SELECT '戏曲与曲艺', '1355', 174 UNION ALL
    SELECT '美术与书法', '1356', 175 UNION ALL
    SELECT '设计', '1357', 176
) AS majors
WHERE NOT EXISTS (
    SELECT 1
    FROM catalog_item existing
    WHERE existing.kind = 'MAJOR'
      AND (existing.name = majors.name
           OR existing.code = majors.code
           OR existing.course_no = CONCAT(majors.code, '00'))
);
