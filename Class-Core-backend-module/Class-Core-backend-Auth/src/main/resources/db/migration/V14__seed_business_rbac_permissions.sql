INSERT INTO sys_permission (id, code, name, type, path) VALUES
    (UUID(), 'menu.courses', '课程', 'menu', '/pages/courses/index'),
    (UUID(), 'menu.assessment', '测验与练习', 'menu', '/pages/quiz-list/index'),
    (UUID(), 'menu.question-bank', '题库与试卷', 'menu', '/pages/question-bank/index'),
    (UUID(), 'menu.discussion', '课程讨论', 'menu', '/pages/discussion-list/index'),
    (UUID(), 'menu.votes', '课程投票', 'menu', '/pages/vote-list/index'),
    (UUID(), 'menu.materials', '课程资料', 'menu', '/pages/materials/index'),
    (UUID(), 'menu.ai', '课程 AI 助教', 'menu', '/pages/quiz-list/index'),
    (UUID(), 'menu.notifications', '我的消息', 'menu', '/pages/notifications/index')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    path = VALUES(path);

INSERT INTO sys_permission (id, code, name, type, parent_id)
SELECT UUID(), seed_permission.code, seed_permission.name, 'operation', menu.id
FROM (
    SELECT 'course.read' AS code, '查看课程' AS name, 'menu.courses' AS parent_code
    UNION ALL SELECT 'course.create', '创建课程', 'menu.courses'
    UNION ALL SELECT 'course.manage', '管理课程', 'menu.courses'
    UNION ALL SELECT 'course.review', '提交课程审核', 'menu.courses'
    UNION ALL SELECT 'course.archive', '归档课程', 'menu.courses'
    UNION ALL SELECT 'course.join', '申请加入课程', 'menu.courses'
    UNION ALL SELECT 'course.applications.mine', '查看我的加入申请', 'menu.courses'
    UNION ALL SELECT 'course.applications.manage', '查看课程加入申请', 'menu.courses'
    UNION ALL SELECT 'course.members.read', '查看课程成员', 'menu.courses'
    UNION ALL SELECT 'course.members.manage', '管理课程成员', 'menu.courses'
    UNION ALL SELECT 'question-bank.read', '查看题库', 'menu.question-bank'
    UNION ALL SELECT 'question-bank.manage', '管理题库', 'menu.question-bank'
    UNION ALL SELECT 'assessment.read', '查看测验', 'menu.assessment'
    UNION ALL SELECT 'assessment.manage', '管理测验', 'menu.assessment'
    UNION ALL SELECT 'assessment.take', '参加测验', 'menu.assessment'
    UNION ALL SELECT 'assessment.grade', '评阅作答', 'menu.assessment'
    UNION ALL SELECT 'discussion.read', '查看研讨', 'menu.discussion'
    UNION ALL SELECT 'discussion.manage', '管理研讨', 'menu.discussion'
    UNION ALL SELECT 'discussion.participate', '参与研讨', 'menu.discussion'
    UNION ALL SELECT 'discussion.moderate', '管理研讨内容', 'menu.discussion'
    UNION ALL SELECT 'vote.read', '查看投票', 'menu.votes'
    UNION ALL SELECT 'vote.manage', '管理投票', 'menu.votes'
    UNION ALL SELECT 'vote.participate', '参与投票', 'menu.votes'
    UNION ALL SELECT 'material.read', '查看课程资料', 'menu.materials'
    UNION ALL SELECT 'material.manage', '管理课程资料', 'menu.materials'
    UNION ALL SELECT 'material.download', '下载课程资料', 'menu.materials'
    UNION ALL SELECT 'material.preview', '预览课程资料', 'menu.materials'
    UNION ALL SELECT 'notification.read', '查看消息', 'menu.notifications'
    UNION ALL SELECT 'notification.manage', '发送课程通知', 'menu.notifications'
    UNION ALL SELECT 'feedback.submit', '提交与查看反馈', 'menu.notifications'
    UNION ALL SELECT 'ai.use', '使用课程 AI', 'menu.ai'
    UNION ALL SELECT 'ai.teach', '配置测验 AI 辅助', 'menu.ai'
    UNION ALL SELECT 'statistics.read', '查看课程统计', 'menu.assessment'
    UNION ALL SELECT 'statistics.self', '查看个人学习统计', 'menu.assessment'
) AS seed_permission
JOIN sys_permission menu ON menu.code = seed_permission.parent_code
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    type = VALUES(type),
    parent_id = VALUES(parent_id);

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.code IN (
    'menu.courses', 'menu.assessment', 'menu.question-bank', 'menu.discussion',
    'menu.votes', 'menu.materials', 'menu.ai', 'menu.notifications',
    'course.read', 'course.create', 'course.manage', 'course.review', 'course.archive',
    'course.applications.manage', 'course.members.read', 'course.members.manage',
    'question-bank.read', 'question-bank.manage',
    'assessment.read', 'assessment.manage', 'assessment.grade',
    'discussion.read', 'discussion.manage', 'discussion.participate', 'discussion.moderate',
    'vote.read', 'vote.manage', 'vote.participate',
    'material.read', 'material.manage', 'material.download', 'material.preview',
    'notification.read', 'notification.manage', 'ai.use', 'ai.teach', 'statistics.read'
)
WHERE r.code = 'teacher';

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.code IN (
    'menu.courses', 'menu.assessment', 'menu.discussion', 'menu.votes',
    'menu.materials', 'menu.ai', 'menu.notifications',
    'course.read', 'course.join', 'course.applications.mine',
    'assessment.read', 'assessment.take',
    'discussion.read', 'discussion.participate',
    'vote.read', 'vote.participate',
    'material.read', 'material.download', 'material.preview',
    'notification.read', 'feedback.submit', 'ai.use', 'statistics.self'
)
WHERE r.code = 'student';

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
CROSS JOIN sys_permission p
WHERE r.code = 'admin';
