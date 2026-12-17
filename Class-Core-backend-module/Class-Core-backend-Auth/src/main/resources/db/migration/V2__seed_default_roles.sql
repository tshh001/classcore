INSERT INTO sys_role (id, code, name)
SELECT UUID(), 'student', '学生'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'student');

INSERT INTO sys_role (id, code, name)
SELECT UUID(), 'teacher', '教师'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'teacher');

INSERT INTO sys_role (id, code, name)
SELECT UUID(), 'admin', '管理员'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE code = 'admin');
