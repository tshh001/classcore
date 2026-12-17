INSERT INTO catalog_item (id, kind, name, code, course_no, status, sort_order)
SELECT UUID(), items.kind, items.name, NULL, NULL, 1, items.sort_order
FROM (
    SELECT 'DEPARTMENT' AS kind, '计算机学院' AS name, 10 AS sort_order UNION ALL
    SELECT 'DEPARTMENT', '软件学院', 20 UNION ALL
    SELECT 'DEPARTMENT', '信息工程学院', 30 UNION ALL
    SELECT 'DEPARTMENT', '电子工程学院', 40 UNION ALL
    SELECT 'DEPARTMENT', '数学与统计学院', 50 UNION ALL
    SELECT 'DEPARTMENT', '经济管理学院', 60 UNION ALL
    SELECT 'DEPARTMENT', '法学院', 70 UNION ALL
    SELECT 'DEPARTMENT', '教育学院', 80 UNION ALL
    SELECT 'DEPARTMENT', '外国语学院', 90 UNION ALL
    SELECT 'DEPARTMENT', '机械工程学院', 100 UNION ALL
    SELECT 'DEPARTMENT', '土木与建筑学院', 110 UNION ALL
    SELECT 'DEPARTMENT', '生命科学学院', 120 UNION ALL
    SELECT 'DEPARTMENT', '医学院', 130 UNION ALL
    SELECT 'DEPARTMENT', '人文与社会科学学院', 140 UNION ALL
    SELECT 'DEPARTMENT', '艺术与设计学院', 150 UNION ALL
    SELECT 'TITLE', '助教', 10 UNION ALL
    SELECT 'TITLE', '讲师', 20 UNION ALL
    SELECT 'TITLE', '副教授', 30 UNION ALL
    SELECT 'TITLE', '教授', 40 UNION ALL
    SELECT 'TITLE', '助理研究员', 50 UNION ALL
    SELECT 'TITLE', '副研究员', 60 UNION ALL
    SELECT 'TITLE', '研究员', 70 UNION ALL
    SELECT 'TITLE', '实验员', 80 UNION ALL
    SELECT 'TITLE', '实验师', 90 UNION ALL
    SELECT 'TITLE', '高级实验师', 100
) AS items
WHERE NOT EXISTS (
    SELECT 1
    FROM catalog_item existing
    WHERE existing.kind = items.kind AND existing.name = items.name
);
