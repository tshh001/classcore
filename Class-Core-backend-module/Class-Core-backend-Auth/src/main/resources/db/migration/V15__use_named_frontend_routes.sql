UPDATE sys_permission
SET path = LEFT(path, CHAR_LENGTH(path) - 6)
WHERE type = 'menu'
  AND path LIKE '/pages/%/index';

UPDATE notification
SET target_url = CONCAT(
    LEFT(target_url, LOCATE('/index', target_url) - 1),
    SUBSTRING(target_url, LOCATE('/index', target_url) + 6)
)
WHERE target_url LIKE '/pages/%/index%';
