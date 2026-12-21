# 后端本地存储

课程资料和数据库备份默认保存在应用工作目录下的 `resource/materials` 与
`resource/backups`。可通过 `CLASSCORE_STORAGE_ROOT` 指定两者共同的外部根目录；
例如设置为 `./data` 可继续使用旧版默认的 `data/materials` 和 `data/backups` 位置。
相对路径以启动应用时的工作目录为基准。

更改根目录不会删除、覆盖或自动搬迁旧文件。切换路径前，请自行备份并迁移需要保留的
文件，或继续将根目录配置为原来的 `./data`。

课程资料上传默认允许单文件 100MB、单请求 110MB，可通过
`CLASSCORE_MAX_UPLOAD_SIZE` 和 `CLASSCORE_MAX_REQUEST_SIZE` 调整。后台“存储策略”的文件上限
不能高于 Web 服务器 Multipart 上限，否则请求会在进入业务校验前被拒绝。

## 账号角色

Flyway 会补齐 `student`（学生）、`teacher`（教师）和 `admin`（管理员）默认角色；
已存在的同编码角色会保留，不覆盖其 ID 或显示名称。管理员创建账号时未指定角色会默认分配学生
角色。自助注册页面可选择学生或教师；未传注册角色的
旧客户端仍默认分配学生角色。公开注册只接受这两种角色，管理员角色不会出现在注册页面，也不能
通过注册 API 申请。管理员可在用户管理页面调整账号角色，用户角色更新至少保留一个角色。

全新空库的首个管理员不通过公开接口创建。先生成 BCrypt 密码哈希并替换
`src/main/resources/db/manual/create_admin.sql` 中的 `@admin_password_hash`，再由数据库管理员
手工执行该文件。脚本会创建或复用 `admin` 角色、写入管理员账号、关联角色，并把当前全部权限点
授予管理员角色；重复执行不会覆盖已有账号密码。后续管理员仍可通过管理工作台创建账号和调整角色。

自助注册成功时，用户和角色关系在同一事务中写入，因此角色权限立即生效；注册流程不会自动登录，
用户首次登录时会从 RBAC 关系加载对应权限和菜单。学院、专业、班级、职称等资料由用户注册后在
“我的空间”中自行完善。

Flyway V11 将“软件学院”合并到“计算机学院”：已有专业、用户和课程引用会先迁移到计算机学院，
然后删除软件学院字典项，保留计算机学院。

Flyway V14 初始化教师、学生、管理员的业务权限目录及默认角色授权。API 按 HTTP 方法和路由检查
`sys_role_permission` 中的操作权限；课程负责人、成员身份和业务状态仍由原有服务逻辑继续校验。
受保护业务路由若未登记权限会默认拒绝，避免新增接口遗漏授权。管理员角色作为超级角色可访问业务
API；`/admin/**` 管理接口仍要求管理员角色。前端菜单和课程操作按钮依据同一权限码显示，但不能替代
后端鉴权。首页会重新读取当前账号权限；管理员调整角色权限后，目标用户返回首页或重新登录即可刷新
本地菜单权限缓存。

## 专业课程号与班级加入码

现有数据库由 Flyway 迁移升级；不要为更新目录而重跑 `schema.sql`，它会删除并重建整个
`class_core` 数据库。

专业目录从教育部《研究生教育学科专业目录（2022年）》选取常见学科和专业学位类别，
参考：[教育部目录通知及附件](https://www.moe.gov.cn/srcsite/A22/moe_833/202209/t20220914_660828.html)。
四位目录代码对应的六位专业课程号按“目录代码 + `00`”生成；若管理员维护六位目录代码，则课程号
与目录代码相同。教师和管理员创建课程时从目录中选择；未纳入的冷门或校本专业可在管理端“考研专业”
目录中新增。现有课程的编号字段保持为空，不会被自动改写。

专业课程号代表专业归类，不唯一标识一个班级；不同教师可以使用同一编号。学生仍使用教师为具体课程
设置的唯一“班级加入码”提交申请，成员关系按课程 ID 分开保存，不会因课程号相同而加入同一班。

## 教学 AI

独立模块 `Class-Core-backend-ai` 为教师和学生提供课程资料问答、教师辅助出题、受控测验答题、
图片题识别和学生短板分析。管理员即使同时具有其他角色也会被后端拒绝，不能使用教学 AI。

默认路由是本地 DeepSeek 优先，本地不可用时回退千问，以减少云端额度消耗：

```text
CLASSCORE_AI_ENABLED=true
CLASSCORE_AI_PROVIDER_ORDER=local-first
CLASSCORE_DEEPSEEK_BASE_URL=http://127.0.0.1:11434/v1
CLASSCORE_DEEPSEEK_MODEL=deepseek-r1:latest
CLASSCORE_DEEPSEEK_API_KEY=
CLASSCORE_QWEN_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
CLASSCORE_QWEN_MODEL=qwen4-max
CLASSCORE_QWEN_API_KEY=
```

`CLASSCORE_QWEN_API_KEY` 也兼容读取 `DASHSCOPE_API_KEY` 和旧的
`CLASSCORE_AI_API_KEY`。图片请求优先使用千问多模态；图片限制默认 5 MiB，可通过
`CLASSCORE_AI_MAX_IMAGE_BYTES` 调整。文本、PDF 和常见 Office 课程资料会在服务器本地解析，再按
当前课程、角色可见范围检索：学生仅可读取 `ALL` 资料，课程教师可读取全部资料，默认上下文上限
60000 字符。解析不依赖付费服务；扫描版 PDF 若没有文本层，仍需图片模型或可选 OCR MCP。

可选图像 MCP 使用 Streamable HTTP/JSON-RPC `tools/call`，默认关闭，不会自动连接或安装第三方
服务。确认服务可信后再配置 `CLASSCORE_AI_MCP_ENABLED=true`、
`CLASSCORE_AI_MCP_ENDPOINT`、`CLASSCORE_AI_MCP_TOOL` 和可选的
`CLASSCORE_AI_MCP_API_KEY`。MCP 失败不会阻断已配置的千问图像能力。

测验的 AI 权限由教师逐场开启，默认关闭。学生必须是课程有效成员、拥有本人进行中的作答，且测验
开启 AI 后才能调用按题辅助；请求只携带题干、选项和学生可见课程资料，不向模型发送数据库标准答案。
