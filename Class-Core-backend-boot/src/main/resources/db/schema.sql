-- WARNING: Destructive fresh-database bootstrap only; this script drops and recreates class_core.
DROP DATABASE IF EXISTS class_core;
CREATE DATABASE class_core DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE class_core;

CREATE TABLE sys_user (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    account VARCHAR(100) NOT NULL UNIQUE COMMENT '登录账号，必须唯一。',
    password_hash VARCHAR(255) NOT NULL COMMENT '单向哈希后的密码；不得保存或返回明文密码。',
    name VARCHAR(100) NOT NULL COMMENT '用户显示姓名。',
    status INT NOT NULL DEFAULT 1 COMMENT '账号状态；用于启用或停用登录，具体编码需与用户状态约定一致。',
    department VARCHAR(100) COMMENT '用户所属院系或部门名称。',
    department_id VARCHAR(64) COMMENT '所属学院字典项 id。',
    major_id VARCHAR(64) COMMENT '学生专业字典项 id。',
    class_number VARCHAR(20) COMMENT '学生班级序号。',
    title VARCHAR(100) COMMENT '用户职称或岗位名称。',
    class_name VARCHAR(100) COMMENT '学生所属班级名称。',
    contact VARCHAR(255) COMMENT '用户联系方式；按权限限制展示。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户与登录账户；账号只保存密码哈希，不保存明文密码。';

CREATE TABLE sys_role (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    code VARCHAR(100) NOT NULL UNIQUE COMMENT '角色唯一编码，供权限判断使用，如 teacher、student。',
    name VARCHAR(100) NOT NULL COMMENT '角色的界面显示名称。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC 角色定义；一条记录表示一种可授予用户的角色。';
INSERT INTO sys_role (id, code, name) VALUES
    (UUID(), 'student', '学生'),
    (UUID(), 'teacher', '教师'),
    (UUID(), 'admin', '管理员');
CREATE TABLE sys_permission (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    code VARCHAR(150) NOT NULL UNIQUE COMMENT '权限唯一编码，供 Sa-Token 权限校验使用。',
    name VARCHAR(100) NOT NULL COMMENT '权限或菜单的显示名称。',
    type VARCHAR(32) NOT NULL COMMENT '节点类型，如菜单、页面或操作权限。',
    parent_id VARCHAR(64) COMMENT '父权限节点 id；为空表示顶层节点。',
    path VARCHAR(255) COMMENT '前端菜单或页面路由路径。',
    FOREIGN KEY (parent_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RBAC 权限点和菜单节点定义。';
CREATE TABLE sys_user_role (
    user_id VARCHAR(64) NOT NULL COMMENT '被授予角色的用户 id。',
    role_id VARCHAR(64) NOT NULL COMMENT '授予用户的角色 id。',
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户与角色的多对多关联表。';
CREATE TABLE sys_role_permission (
    role_id VARCHAR(64) NOT NULL COMMENT '拥有该权限的角色 id。',
    permission_id VARCHAR(64) NOT NULL COMMENT '授予角色的权限 id。',
    PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES sys_role(id),
    FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色与权限的多对多关联表。';
CREATE TABLE catalog_item (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    kind VARCHAR(32) NOT NULL COMMENT '字典类别，用于区分课程分类等通用条目。',
    name VARCHAR(100) NOT NULL COMMENT '字典项名称。',
    status INT NOT NULL DEFAULT 1 COMMENT '当前业务状态；具体状态值由对应业务状态约定定义。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '同一类别下的展示顺序，数值越小通常越靠前。',
    UNIQUE KEY uk_catalog_kind_name (kind, name),
    KEY idx_catalog_kind_status (kind, status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程分类等通用数据字典条目。';
CREATE TABLE department_dictionary (
    id VARCHAR(64) PRIMARY KEY COMMENT '学院字典项唯一标识。',
    name VARCHAR(100) NOT NULL UNIQUE COMMENT '学院名称。',
    status INT NOT NULL DEFAULT 1 COMMENT '是否启用。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院/院系独立字典。';
CREATE TABLE major_dictionary (
    id VARCHAR(64) PRIMARY KEY COMMENT '专业字典项唯一标识。',
    department_id VARCHAR(64) COMMENT '所属学院；管理员负责建立归属关系。',
    name VARCHAR(100) NOT NULL COMMENT '专业名称。',
    code VARCHAR(6) NOT NULL COMMENT '研究生教育学科专业目录代码。',
    course_no CHAR(6) NOT NULL COMMENT '对应的六位专业课程号。',
    status INT NOT NULL DEFAULT 1 COMMENT '是否启用。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '展示顺序。',
    UNIQUE KEY uk_major_code (code),
    UNIQUE KEY uk_major_course_no (course_no),
    UNIQUE KEY uk_major_id_department (id, department_id),
    KEY idx_major_department_status (department_id, status, sort_order),
    FOREIGN KEY (department_id) REFERENCES department_dictionary(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='独立专业字典及其所属学院关系。';
ALTER TABLE sys_user
    ADD KEY idx_user_department (department_id),
    ADD KEY idx_user_major_department (major_id, department_id),
    ADD CONSTRAINT fk_user_department_dictionary
        FOREIGN KEY (department_id) REFERENCES department_dictionary(id),
    ADD CONSTRAINT fk_user_major_department_dictionary
        FOREIGN KEY (major_id, department_id) REFERENCES major_dictionary(id, department_id);
CREATE TABLE course (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    name VARCHAR(200) NOT NULL COMMENT '名称或显示标题。',
    course_no CHAR(6) COMMENT '六位专业课程号，可由不同教师的不同班级复用。',
    major_code VARCHAR(6) COMMENT '对应的研究生教育学科专业目录代码。',
    class_id VARCHAR(64) COMMENT '对应的专业班级字典项 id；历史课程允许为空。',
    semester VARCHAR(50) NOT NULL COMMENT '课程所属学期，如 2026-2027-1。',
    department_id VARCHAR(64) COMMENT '课程所属院系字典项 id。',
    category_id VARCHAR(64) COMMENT '课程分类字典项 id。',
    assessment_method VARCHAR(100) COMMENT '课程考核方式的说明或编码。',
    teacher_id VARCHAR(64) NOT NULL COMMENT '课程负责人对应的用户 id。',
    status VARCHAR(32) NOT NULL COMMENT '课程生命周期状态，如草稿、待审核、已发布或已驳回。',
    join_code VARCHAR(100) UNIQUE COMMENT '学生申请加入课程时使用的邀请码；应限制可见和访问。',
    review_reason TEXT COMMENT '课程审核驳回或处理说明。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间。',
    KEY idx_course_course_no (course_no),
    KEY idx_course_class (class_id),
    FOREIGN KEY (teacher_id) REFERENCES sys_user(id),
    FOREIGN KEY (department_id) REFERENCES department_dictionary(id),
    FOREIGN KEY (category_id) REFERENCES catalog_item(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程基础信息、负责人、学期、审核状态及加入码。';
CREATE TABLE course_member (
    course_id VARCHAR(64) NOT NULL COMMENT '所属课程的 id。',
    user_id VARCHAR(64) NOT NULL COMMENT '关联用户的 id。',
    status VARCHAR(32) NOT NULL COMMENT '成员关系状态，如待生效、有效或已移除。',
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '成员关系建立时间。',
    PRIMARY KEY (course_id, user_id),
    FOREIGN KEY (course_id) REFERENCES course(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程与用户的成员关系及成员状态。';
CREATE TABLE course_join_application (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '所属课程的 id。',
    user_id VARCHAR(64) NOT NULL COMMENT '关联用户的 id。',
    status VARCHAR(32) NOT NULL COMMENT '加入申请状态，如待审核、通过或驳回。',
    reason TEXT COMMENT '申请人填写的申请说明。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    reviewed_at DATETIME COMMENT '教师完成审核的时间。',
    reviewer_id VARCHAR(64) COMMENT '执行审核的教师用户 id。',
    KEY idx_join_course_status (course_id, status),
    KEY idx_join_user (user_id),
    FOREIGN KEY (course_id) REFERENCES course(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (reviewer_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户申请加入课程及审核过程记录。';
CREATE TABLE discussion (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '所属课程的 id。',
    title VARCHAR(200) NOT NULL COMMENT '标题。',
    requirement TEXT COMMENT '研讨任务说明和发言要求。',
    anonymous_enabled BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否允许该研讨中的发言匿名展示。',
    starts_at DATETIME COMMENT '研讨开始时间。',
    ends_at DATETIME COMMENT '研讨截止时间。',
    status VARCHAR(32) NOT NULL COMMENT '研讨发布、开放或关闭状态。',
    pinned BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否置顶显示。',
    close_reason TEXT COMMENT '管理员提前结束活动的原因。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    KEY idx_discussion_course (course_id),
    FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程内的研讨主题、开放时间和发布状态。';
CREATE TABLE discussion_post (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    discussion_id VARCHAR(64) NOT NULL COMMENT '所属研讨主题的 id。',
    parent_id VARCHAR(64) COMMENT '被回复的发言 id；为空表示主题下的顶层发言。',
    user_id VARCHAR(64) NOT NULL COMMENT '关联用户的 id。',
    content TEXT NOT NULL COMMENT '正文内容。',
    anonymous BOOLEAN NOT NULL DEFAULT FALSE COMMENT '该条发言是否向其他学生匿名展示。',
    pinned BOOLEAN NOT NULL DEFAULT FALSE COMMENT '教师是否置顶该发言。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    KEY idx_post_discussion (discussion_id),
    FOREIGN KEY (discussion_id) REFERENCES discussion(id),
    FOREIGN KEY (parent_id) REFERENCES discussion_post(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='研讨主题下的发言和回复；parent_id 指向被回复的发言。';
CREATE TABLE discussion_post_like (
    post_id VARCHAR(64) NOT NULL COMMENT '被点赞的发言 id。',
    user_id VARCHAR(64) NOT NULL COMMENT '执行点赞的用户 id。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    PRIMARY KEY (post_id, user_id),
    FOREIGN KEY (post_id) REFERENCES discussion_post(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户对研讨发言的点赞关系。';
CREATE TABLE content_report (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    reporter_id VARCHAR(64) NOT NULL COMMENT '提交举报的用户 id。',
    target_type VARCHAR(32) NOT NULL COMMENT '被举报对象类型，如研讨发言或题目。',
    target_id VARCHAR(64) NOT NULL COMMENT '被举报对象的业务 id。',
    reason TEXT NOT NULL COMMENT '举报原因。',
    status VARCHAR(32) NOT NULL COMMENT '当前业务状态；具体状态值由对应业务状态约定定义。',
    context TEXT COMMENT '提交举报时保存的上下文，便于管理员判断。',
    resolution_action VARCHAR(32) COMMENT '管理员处理方式，如删除内容或驳回举报。',
    resolution_reason TEXT COMMENT '管理员处理说明。',
    resolver_id VARCHAR(64) COMMENT '处理举报的管理员用户 id。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    resolved_at DATETIME COMMENT '举报处理完成时间。',
    KEY idx_report_target (target_type, target_id),
    FOREIGN KEY (reporter_id) REFERENCES sys_user(id),
    FOREIGN KEY (resolver_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户提交的内容举报及管理员处理记录。';
CREATE TABLE knowledge_point (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '知识点所属课程 id。',
    name VARCHAR(200) NOT NULL COMMENT '知识点名称。',
    parent_id VARCHAR(64) COMMENT '父知识点 id；为空表示课程知识点树的根节点。',
    FOREIGN KEY (course_id) REFERENCES course(id),
    FOREIGN KEY (parent_id) REFERENCES knowledge_point(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程知识点及父子层级关系。';
CREATE TABLE question (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) COMMENT '课程私有题目所属课程 id；共享题目可为空。',
    owner_id VARCHAR(64) NOT NULL COMMENT '题目创建者用户 id。',
    scope VARCHAR(32) NOT NULL COMMENT '题目可见范围，如个人、课程或共享题库。',
    type VARCHAR(32) NOT NULL COMMENT '题型，如单选、多选、判断或主观题。',
    stem TEXT NOT NULL COMMENT '题目题干。',
    answer JSON NOT NULL COMMENT '标准答案 JSON；按题型保存答案值或选项 id 数组。',
    analysis TEXT COMMENT '答案解析。',
    review_status VARCHAR(32) NOT NULL COMMENT '共享题目审核状态。',
    review_reason TEXT COMMENT '题目审核意见或驳回原因。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    FOREIGN KEY (course_id) REFERENCES course(id),
    FOREIGN KEY (owner_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库题目正文、答案、解析和共享审核信息。';
CREATE TABLE question_option (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    question_id VARCHAR(64) NOT NULL COMMENT '选项所属的题目 id。',
    content TEXT NOT NULL COMMENT '选项显示内容。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '选项显示顺序。',
    FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='选择题的选项内容和显示顺序。';
CREATE TABLE question_knowledge_point (
    question_id VARCHAR(64) NOT NULL COMMENT '关联的题目 id。',
    knowledge_point_id VARCHAR(64) NOT NULL COMMENT '关联的知识点 id。',
    PRIMARY KEY (question_id, knowledge_point_id),
    FOREIGN KEY (question_id) REFERENCES question(id),
    FOREIGN KEY (knowledge_point_id) REFERENCES knowledge_point(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目与知识点的多对多关联。';
CREATE TABLE paper (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    owner_id VARCHAR(64) NOT NULL COMMENT '试卷创建者用户 id。',
    name VARCHAR(200) NOT NULL COMMENT '试卷名称。',
    status VARCHAR(32) NOT NULL COMMENT '试卷编辑或发布状态。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    FOREIGN KEY (owner_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷基础信息及所有者。';
CREATE TABLE paper_question (
    paper_id VARCHAR(64) NOT NULL COMMENT '所属试卷 id。',
    question_id VARCHAR(64) NOT NULL COMMENT '纳入试卷的题目 id。',
    score DECIMAL(10,2) NOT NULL COMMENT '该题在试卷中的满分。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '题目在试卷中的显示顺序。',
    PRIMARY KEY (paper_id, question_id),
    FOREIGN KEY (paper_id) REFERENCES paper(id),
    FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷包含的题目、分值和题目顺序。';
CREATE TABLE ai_question_generation_task (
    id VARCHAR(64) PRIMARY KEY COMMENT '任务唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '题目所属课程。',
    user_id VARCHAR(64) NOT NULL COMMENT '发起任务的教师用户。',
    topic VARCHAR(500) NOT NULL COMMENT '题目生成主题。',
    question_type VARCHAR(50) NOT NULL COMMENT '题型要求。',
    difficulty VARCHAR(50) NOT NULL COMMENT '难度要求。',
    include_materials BOOLEAN NOT NULL DEFAULT TRUE COMMENT '是否结合课程资料。',
    material_context MEDIUMTEXT NOT NULL COMMENT '提交时用于生成的课程资料上下文。',
    material_sources TEXT NOT NULL COMMENT '资料来源 JSON。',
    requested_count INT NOT NULL COMMENT '要求生成的题目总数。',
    generated_count INT NOT NULL DEFAULT 0 COMMENT '已完成生成的题目数。',
    answer MEDIUMTEXT NOT NULL COMMENT '目前已生成的题目 JSON 数组。',
    provider VARCHAR(255) COMMENT '已使用的模型服务。',
    status VARCHAR(20) NOT NULL COMMENT '任务待处理、运行中、完成或失败。',
    error_message VARCHAR(1000) COMMENT '生成失败原因。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_ai_question_task_status_created (status, created_at),
    KEY idx_ai_question_task_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='持久化 AI 出题任务及逐批生成结果。';
CREATE TABLE quiz (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '测验所属课程 id。',
    paper_id VARCHAR(64) NOT NULL COMMENT '测验使用的试卷 id。',
    title VARCHAR(200) NOT NULL COMMENT '测验标题。',
    starts_at DATETIME COMMENT '允许开始作答的时间。',
    ends_at DATETIME COMMENT '测验关闭时间。',
    duration_minutes INT COMMENT '学生开始后可用的答题分钟数。',
    max_attempts INT COMMENT '每名学生最多允许作答的次数。',
    status VARCHAR(32) NOT NULL COMMENT '测验草稿、发布、进行中或结束状态。',
    results_published BOOLEAN NOT NULL DEFAULT FALSE COMMENT '教师是否已向学生公布成绩。',
    ai_enabled BOOLEAN NOT NULL DEFAULT FALSE COMMENT '教师是否允许学生在该测验作答期间使用 AI 辅助。',
    allow_late_submission BOOLEAN NOT NULL DEFAULT FALSE COMMENT '教师是否允许学生在截止后或结束后补交作答。',
    close_reason TEXT COMMENT '管理员提前结束活动的原因。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    FOREIGN KEY (course_id) REFERENCES course(id),
    FOREIGN KEY (paper_id) REFERENCES paper(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程测验安排、开放时间、作答限制和成绩公布状态。';
CREATE TABLE quiz_question (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    quiz_id VARCHAR(64) NOT NULL COMMENT '所属测验 id。',
    question_id VARCHAR(64) NOT NULL COMMENT '来源题库的题目 id。',
    type VARCHAR(32) NOT NULL COMMENT '发布时固定的题型。',
    stem TEXT NOT NULL COMMENT '发布时固定的题干快照，避免题库改题影响已发布测验。',
    options_snapshot JSON COMMENT '发布时固定的选项 JSON 快照。',
    answer_snapshot JSON NOT NULL COMMENT '发布时固定的标准答案 JSON；不可在作答 API 中泄露给学生。',
    analysis_snapshot TEXT COMMENT '发布时固定的题目解析快照。',
    knowledge_points_snapshot JSON COMMENT '发布时固定的知识点 id JSON 数组。',
    score DECIMAL(10,2) NOT NULL COMMENT '该题在此次测验中的满分。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '题目在测验中的显示顺序。',
    UNIQUE KEY uk_quiz_question (quiz_id, question_id),
    FOREIGN KEY (quiz_id) REFERENCES quiz(id),
    FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测验发布时保存的题目快照、答案快照和分值。';
CREATE TABLE quiz_attempt (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    quiz_id VARCHAR(64) NOT NULL COMMENT '所属测验的 id。',
    user_id VARCHAR(64) NOT NULL COMMENT '作答学生用户 id。',
    attempt_no INT NOT NULL COMMENT '该学生对该测验的第几次作答，从 1 开始。',
    started_at DATETIME NOT NULL COMMENT '本次作答开始时间。',
    deadline_at DATETIME NOT NULL COMMENT '本次作答最晚提交时间。',
    status VARCHAR(32) NOT NULL COMMENT '作答进行中、已提交或待批改等状态。',
    submitted_at DATETIME COMMENT '学生提交或系统自动提交的时间。',
    objective_score DECIMAL(10,2) COMMENT '客观题自动批改所得分数。',
    total_score DECIMAL(10,2) COMMENT '本次测验最终总分；主观题未批改时可能为空。',
    UNIQUE KEY uk_attempt (quiz_id, user_id, attempt_no),
    FOREIGN KEY (quiz_id) REFERENCES quiz(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生一次测验作答记录及得分、提交状态。';
CREATE TABLE quiz_attempt_answer (
    attempt_id VARCHAR(64) NOT NULL COMMENT '所属测验作答记录 id。',
    quiz_question_id VARCHAR(64) NOT NULL COMMENT '本次作答对应的测验题目快照 id。',
    answer JSON COMMENT '学生提交的答案 JSON。',
    score DECIMAL(10,2) COMMENT '该题当前批改得分。',
    grading_status VARCHAR(32) COMMENT '该题未批改、自动批改或教师已批改状态。',
    comment TEXT COMMENT '教师对该题的批改意见。',
    saved_at DATETIME COMMENT '答案最近保存时间。',
    PRIMARY KEY (attempt_id, quiz_question_id),
    FOREIGN KEY (attempt_id) REFERENCES quiz_attempt(id),
    FOREIGN KEY (quiz_question_id) REFERENCES quiz_question(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='一次作答中学生对单道题目的答案和批改结果。';
CREATE TABLE grade_correction_request (
    id VARCHAR(64) PRIMARY KEY,
    quiz_id VARCHAR(64) NOT NULL,
    attempt_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    teacher_id VARCHAR(64) NOT NULL,
    requested_by_admin_id VARCHAR(64) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_by_teacher_id VARCHAR(64),
    completed_at DATETIME,
    KEY idx_grade_correction_teacher_status (teacher_id, status, created_at),
    KEY idx_grade_correction_attempt_status (attempt_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE grade_correction_item (
    id VARCHAR(64) PRIMARY KEY,
    request_id VARCHAR(64) NOT NULL,
    question_id VARCHAR(64) NOT NULL,
    old_score DECIMAL(10,2),
    old_comment TEXT,
    new_score DECIMAL(10,2) NOT NULL,
    new_comment TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_grade_correction_item_request (request_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE vote (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '投票所属课程 id。',
    title VARCHAR(200) NOT NULL COMMENT '投票标题或问题。',
    selection_mode VARCHAR(32) NOT NULL COMMENT '选择规则，如单选或多选。',
    starts_at DATETIME COMMENT '允许投票的开始时间。',
    ends_at DATETIME COMMENT '投票截止时间。',
    status VARCHAR(32) NOT NULL COMMENT '投票草稿、开放或结束状态。',
    close_reason TEXT COMMENT '管理员提前结束活动的原因。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程投票活动、选项规则和开放时间。';
CREATE TABLE vote_option (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    vote_id VARCHAR(64) NOT NULL COMMENT '选项所属的投票 id。',
    content TEXT NOT NULL COMMENT '投票选项文本。',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '选项显示顺序。',
    FOREIGN KEY (vote_id) REFERENCES vote(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票活动的候选选项。';
CREATE TABLE vote_ballot (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    vote_id VARCHAR(64) NOT NULL COMMENT '选票所属投票 id。',
    user_id VARCHAR(64) NOT NULL COMMENT '提交选票的用户 id；与投票 id 联合唯一，限制一人一票。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    UNIQUE KEY uk_vote_ballot (vote_id, user_id),
    FOREIGN KEY (vote_id) REFERENCES vote(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='一名用户对一次投票提交的选票。';
CREATE TABLE vote_ballot_option (
    ballot_id VARCHAR(64) NOT NULL COMMENT '该选项所属选票 id。',
    option_id VARCHAR(64) NOT NULL COMMENT '本张选票选择的选项 id。',
    PRIMARY KEY (ballot_id, option_id),
    FOREIGN KEY (ballot_id) REFERENCES vote_ballot(id),
    FOREIGN KEY (option_id) REFERENCES vote_option(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='选票所选的选项；支持一票选择多个选项。';
CREATE TABLE material (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    course_id VARCHAR(64) NOT NULL COMMENT '资料所属课程 id。',
    name VARCHAR(255) NOT NULL COMMENT '资料显示名称。',
    storage_key VARCHAR(500) NOT NULL COMMENT '服务端文件系统中的内部文件键，不是可公开访问的 URL。',
    size BIGINT NOT NULL COMMENT '文件大小，单位为字节。',
    content_type VARCHAR(255) COMMENT '文件 MIME 类型。',
    visibility VARCHAR(32) NOT NULL COMMENT '资料可见范围，如全体课程成员或教师。',
    downloadable BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否允许下载；为 false 时只能按预设方式查看。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '资料内容或元数据最后更新时间。',
    FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程资料元数据；文件内容由服务端文件系统保存。';
CREATE TABLE material_download (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    material_id VARCHAR(64) NOT NULL COMMENT '被下载的资料 id。',
    user_id VARCHAR(64) NOT NULL COMMENT '执行下载的用户 id。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    FOREIGN KEY (material_id) REFERENCES material(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户下载课程资料的行为记录。';
CREATE TABLE notification (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    user_id VARCHAR(64) NOT NULL COMMENT '通知接收人用户 id。',
    type VARCHAR(32) NOT NULL COMMENT '通知类别，如课程、研讨或测验提醒。',
    title VARCHAR(200) NOT NULL COMMENT '通知标题。',
    content TEXT COMMENT '通知正文。',
    target_url VARCHAR(500) COMMENT '点击通知后跳转的站内路径。',
    is_read BOOLEAN NOT NULL DEFAULT FALSE COMMENT '接收人是否已读。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    KEY idx_notification_user_read (user_id, is_read),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发给单个用户的站内通知及已读状态。';
CREATE TABLE announcement (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    title VARCHAR(200) NOT NULL COMMENT '标题。',
    content TEXT NOT NULL COMMENT '正文内容。',
    type VARCHAR(32) NOT NULL COMMENT '公告类别。',
    pinned BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否置顶。',
    starts_at DATETIME COMMENT '公告开始展示时间；为空表示不限制开始时间。',
    ends_at DATETIME COMMENT '公告停止展示时间；为空表示不限制结束时间。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面向系统用户展示的公告和有效时间。';
CREATE TABLE feedback (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    submitter_id VARCHAR(64) NOT NULL COMMENT '提交反馈的用户 id。',
    category VARCHAR(100) NOT NULL COMMENT '反馈类别。',
    content TEXT NOT NULL COMMENT '用户提交的反馈正文。',
    status VARCHAR(32) NOT NULL COMMENT '反馈待处理、处理中或已回复状态。',
    reply TEXT COMMENT '管理员给用户的处理回复。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    FOREIGN KEY (submitter_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户提交的意见反馈及管理员回复。';
CREATE TABLE system_setting (
    setting_key VARCHAR(100) PRIMARY KEY COMMENT '系统配置项唯一键。',
    setting_value JSON NOT NULL COMMENT '配置值，使用 JSON 表达字符串、数字、布尔值或对象。',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录最后更新时间。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统参数键值；setting_value 以 JSON 保存配置值。';
CREATE TABLE backup (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    status VARCHAR(32) NOT NULL COMMENT '备份任务排队、运行、成功或失败状态。',
    storage_key VARCHAR(500) COMMENT '备份文件在存储介质中的内部位置。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    completed_at DATETIME COMMENT '备份完成时间；任务未完成时为空。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据库或文件备份任务及备份文件位置。';
CREATE TABLE system_maintenance (
    id TINYINT NOT NULL PRIMARY KEY,
    maintenance_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    operation_id VARCHAR(64),
    active_writes INT UNSIGNED NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO system_maintenance (id, maintenance_enabled, operation_id, active_writes)
VALUES (1, FALSE, NULL, 0);
CREATE TABLE system_operation (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    type VARCHAR(32) NOT NULL COMMENT '系统操作类型，如备份或恢复。',
    status VARCHAR(32) NOT NULL COMMENT '任务排队、运行、成功或失败状态。',
    message TEXT COMMENT '任务进度或错误说明。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    completed_at DATETIME COMMENT '操作完成时间；运行中时为空。'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异步系统操作任务及执行结果。';
CREATE TABLE audit_log (
    id VARCHAR(64) PRIMARY KEY COMMENT '当前记录的唯一标识。',
    user_id VARCHAR(64) COMMENT '执行操作的用户 id；系统任务可为空。',
    type VARCHAR(100) NOT NULL COMMENT '操作名称或操作类型。',
    target_type VARCHAR(32) COMMENT '被操作对象类型。',
    target_id VARCHAR(64) COMMENT '被操作对象的业务 id。',
    result VARCHAR(32) NOT NULL COMMENT '操作成功或失败结果。',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间。',
    KEY idx_audit_user_time (user_id, created_at),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员和系统关键操作审计记录。';

-- Seed the built-in RBAC permissions and role grants (Flyway V14).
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

-- Keep seeded menu links in sync with the named frontend routes (Flyway V15).
UPDATE sys_permission
SET path = LEFT(path, CHAR_LENGTH(path) - 6)
WHERE type = 'menu'
  AND path LIKE '/pages/%/index';

-- Teachers may respond to student feedback (Flyway V16).
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.code = 'feedback.submit'
WHERE r.code = 'teacher';
