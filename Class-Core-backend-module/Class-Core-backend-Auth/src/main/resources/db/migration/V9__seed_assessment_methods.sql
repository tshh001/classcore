INSERT INTO catalog_item (id, kind, name, status, sort_order)
SELECT UUID(), 'ASSESSMENT_METHOD', methods.name, 1, methods.sort_order
FROM (
    SELECT '考试（平时成绩 + 期末考试）' AS name, 10 AS sort_order UNION ALL
    SELECT '考查（过程性评价）', 20 UNION ALL
    SELECT '课程论文', 30 UNION ALL
    SELECT '项目制考核', 40 UNION ALL
    SELECT '实践操作考核', 50 UNION ALL
    SELECT '作品或成果答辩', 60
) methods
WHERE NOT EXISTS (
    SELECT 1
    FROM catalog_item existing
    WHERE existing.kind = 'ASSESSMENT_METHOD'
      AND existing.name = methods.name
);
