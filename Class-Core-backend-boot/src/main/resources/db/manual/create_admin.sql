-- Manual administrator bootstrap for an initialized ClassCore database.
-- Run schema.sql first; it seeds the permission definitions and built-in role grants.
-- The password hash below is BCrypt. The plaintext password is intentionally
-- not stored in this repository. Replace the hash before reusing this script.

USE class_core;

CREATE TEMPORARY TABLE classcore_admin_permission_check (
    permission_count INT NOT NULL CHECK (permission_count > 0)
);
INSERT INTO classcore_admin_permission_check (permission_count)
SELECT COUNT(*) FROM sys_permission;
DROP TEMPORARY TABLE classcore_admin_permission_check;

SET @admin_account = 'admin';
SET @admin_name = '系统管理员';
SET @admin_password_hash = '$2b$12$/T4zhpsU.avbeV44Rra4ReOiEow1D9kQhKyemREI8.v0CeOstBsMO';
--  password: ezFL$2uaEKxUlFwPuW8SlT-y
START TRANSACTION;

INSERT INTO sys_role (id, code, name)
SELECT UUID(), 'admin', '管理员'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'admin');

SET @admin_role_id = (SELECT id FROM sys_role WHERE code = 'admin' LIMIT 1);
SET @admin_user_id = (
    SELECT COALESCE(
        (SELECT id FROM sys_user WHERE account = @admin_account LIMIT 1),
        UUID()
    )
);

INSERT INTO sys_user (
    id, account, password_hash, name, status, created_at, updated_at
)
SELECT
    @admin_user_id, @admin_account, @admin_password_hash, @admin_name, 1, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM sys_user WHERE account = @admin_account
);

INSERT IGNORE INTO sys_user_role (user_id, role_id)
VALUES (@admin_user_id, @admin_role_id);

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT @admin_role_id, permission.id
FROM sys_permission permission;

COMMIT;

SELECT
    user.id,
    user.account,
    user.name,
    role.code AS role_code,
    COUNT(role_permission.permission_id) AS permission_count
FROM sys_user user
JOIN sys_user_role user_role ON user_role.user_id = user.id
JOIN sys_role role ON role.id = user_role.role_id
LEFT JOIN sys_role_permission role_permission ON role_permission.role_id = role.id
WHERE user.account = @admin_account
GROUP BY user.id, user.account, user.name, role.code;
