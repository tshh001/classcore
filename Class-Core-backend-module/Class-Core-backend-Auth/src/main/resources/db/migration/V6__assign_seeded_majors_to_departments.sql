INSERT INTO department_dictionary (id, name, status, sort_order)
SELECT UUID(), departments.name, 1, departments.sort_order
FROM (
    SELECT '体育学院' AS name, 160 AS sort_order UNION ALL
    SELECT '化学与材料学院', 170 UNION ALL
    SELECT '地理与环境学院', 180 UNION ALL
    SELECT '交通运输学院', 190 UNION ALL
    SELECT '农学院', 200
) departments
WHERE NOT EXISTS (
    SELECT 1
    FROM department_dictionary existing
    WHERE existing.name = departments.name
);

UPDATE major_dictionary major
JOIN department_dictionary department
  ON department.name = CASE
    WHEN major.code IN ('0101', '0302', '0303', '0305', '0352', '0501', '0503', '0552', '0553', '0602', '0603', '0651')
      THEN '人文与社会科学学院'
    WHEN LEFT(major.code, 2) = '02' OR LEFT(major.code, 2) = '12'
      THEN '经济管理学院'
    WHEN major.code IN ('0301', '0351')
      THEN '法学院'
    WHEN major.code IN ('0401', '0402', '0451', '0453', '0454')
      THEN '教育学院'
    WHEN major.code IN ('0403', '0452')
      THEN '体育学院'
    WHEN major.code IN ('0502', '0551')
      THEN '外国语学院'
    WHEN major.code IN ('0701', '0714')
      THEN '数学与统计学院'
    WHEN major.code = '0702' OR major.code IN ('0808', '0809')
      THEN '电子工程学院'
    WHEN major.code IN ('0703', '0805', '0817', '0856')
      THEN '化学与材料学院'
    WHEN major.code = '0705' OR major.code IN ('0830', '0857')
      THEN '地理与环境学院'
    WHEN major.code IN ('0710', '0713', '0832', '0860')
      THEN '生命科学学院'
    WHEN major.code IN ('0802', '0804', '0855', '0858')
      THEN '机械工程学院'
    WHEN major.code IN ('0810', '0811', '0854')
      THEN '信息工程学院'
    WHEN major.code IN ('0812', '0835', '0839')
      THEN '计算机学院'
    WHEN major.code IN ('0813', '0814', '0815', '0851', '0853', '0859')
      THEN '土木与建筑学院'
    WHEN major.code IN ('0823', '0861')
      THEN '交通运输学院'
    WHEN LEFT(major.code, 2) = '09'
      THEN '农学院'
    WHEN LEFT(major.code, 2) = '10'
      THEN '医学院'
    WHEN LEFT(major.code, 2) = '13'
      THEN '艺术与设计学院'
  END
SET major.department_id = department.id
WHERE major.department_id IS NULL;
