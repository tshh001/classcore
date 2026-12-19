INSERT INTO catalog_item (id, kind, name, status, sort_order)
SELECT UUID(), items.kind, items.name, 1, items.sort_order
FROM (
    SELECT 'CATEGORY' AS kind, '专业基础课' AS name, 10 AS sort_order UNION ALL
    SELECT 'CATEGORY', '专业核心课', 20 UNION ALL
    SELECT 'CATEGORY', '专业选修课', 30 UNION ALL
    SELECT 'CATEGORY', '公共基础课', 40 UNION ALL
    SELECT 'CATEGORY', '通识教育课', 50 UNION ALL
    SELECT 'CATEGORY', '实践教学课', 60 UNION ALL
    SELECT 'ANNOUNCEMENT_TYPE', '系统通知', 10 UNION ALL
    SELECT 'ANNOUNCEMENT_TYPE', '教学通知', 20 UNION ALL
    SELECT 'ANNOUNCEMENT_TYPE', '活动通知', 30 UNION ALL
    SELECT 'ANNOUNCEMENT_TYPE', '维护公告', 40
) items
WHERE NOT EXISTS (
    SELECT 1
    FROM catalog_item existing
    WHERE existing.kind = items.kind
      AND existing.name = items.name
);
