INSERT IGNORE INTO catalog_item (id, kind, name, status, sort_order)
SELECT UUID(), 'SEMESTER', semester, 1, 10
FROM course
WHERE semester IS NOT NULL
  AND TRIM(semester) <> ''
GROUP BY semester;

INSERT IGNORE INTO catalog_item (id, kind, name, status, sort_order)
SELECT UUID(), 'SEMESTER',
       CONCAT(YEAR(CURDATE()), IF(MONTH(CURDATE()) < 7, ' 春季', ' 秋季')), 1, 20;

INSERT IGNORE INTO catalog_item (id, kind, name, status, sort_order)
SELECT UUID(), 'SEMESTER',
       CONCAT(YEAR(CURDATE()) + IF(MONTH(CURDATE()) < 7, 0, 1),
              IF(MONTH(CURDATE()) < 7, ' 秋季', ' 春季')), 1, 30;
