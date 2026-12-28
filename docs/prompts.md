# AI 使用说明与核心提示词

**使用的 AI 工具**：WorkBuddy 对话式编码助手（底层模型 DeepSeek-V4.1-Flash），通过自然语言对话生成代码与文档草稿。
**使用范围**：数据库脚本初稿、后端实体/DTO/VO/控制器/服务骨架、前端演示页面骨架、接口自动化测试脚本、README 与报告文字及示意图绘制脚本。
**使用原则**：AI 生成的每段代码都在本机实际执行过——`sql/schema.sql`、`sql/data.sql` 在本机 MySQL 26.10 上执行；后端用 Maven 3.9.9 编译打包并启动；`scripts/api_test.py` 共 167 项断言全部通过；报告用 Word 打开更新目录后导出 PDF 逐页检查。下表逐条记录提示词原文、对应文件与我在验证后做的修改。

---

## 1. 建库与种子数据

**提示词原文（节选）**

> 读一下桌面上的任务书和期末报告模板。按任务书要求做后端，题目定为校园场地预约系统。先给我 sql/schema.sql 和 sql/data.sql：表总数不少于 8 张，其中 RBAC 5 张（用户、角色、权限、用户-角色、角色-权限），业务表要有场地、预约单、流转日志；要有主键、外键、唯一约束、CHECK 约束，业务表带 created_at / updated_at；角色至少 3 个（超级管理员、场地管理员、普通师生），权限细分到接口操作级别；种子数据每个角色至少一个演示账号，密码用 BCrypt 存。

**对应文件**：`sql/schema.sql`、`sql/data.sql`

**我做的修改**
1. 给 `sys_user` 增加 `token_version INT NOT NULL DEFAULT 0`，用于退出登录时让旧 JWT 失效（AI 初稿没有这个字段，只依赖前端删令牌）。
2. 预约单表补 `CHECK (status IN (...))`、`CHECK (end_time > start_time)` 与 `(venue_id, start_time, end_time)` 联合索引，支撑时段冲突查询。
3. 全部 4 个演示账号的 BCrypt 哈希由我在本机用 `bcrypt` 库（prefix `2a`，rounds 10）重新生成后写入，避免用固定示例哈希。
4. `schema.sql` 顶部增加应用专用账号 `venue / venue123` 的创建与授权，`data.sql` 用 `SET FOREIGN_KEY_CHECKS=0` 包裹，保证可重复执行。

## 2. 认证与令牌失效

**提示词原文（节选）**

> 实现注册、登录、退出登录、查询当前用户权限。密码 BCrypt 存储，任何接口不能返回 password；登录失败统一提示；退出登录必须在服务端让当前令牌失效，用旧 token 调接口要返回 401。JWT 用 jjwt 0.12.5，有效期 2 小时。不要用 Redis。

**对应文件**：`security/JwtUtil.java`、`security/JwtAuthenticationFilter.java`、`security/RestAuthenticationEntryPoint.java`、`security/RestAccessDeniedHandler.java`、`service/impl/AuthServiceImpl.java`、`controller/AuthController.java`、`config/SecurityConfig.java`

**我做的修改**
1. AI 初稿想用 `ConcurrentHashMap` 黑名单，我改为 `token_version` 版本号方案：过滤器比对载荷 `ver` 与库中字段，并在 `schema.sql` 加了字段。
2. 让过滤器在“用户不存在 / status=0 / 版本号不一致”三种情况都不设置认证信息，交给 `EntryPoint` 统一返回 401，而不是在过滤器里手写响应（避免 401 响应体格式不一致）。
3. 登录时先校验密码再判断是否被禁用，保证“用户不存在”和“密码错误”提示完全一致，禁用账号只在密码正确时才提示。
4. `SecurityConfig` 的 401/403 处理器替换为 JSON 输出，CSRF 关闭、会话 `STATELESS`、CORS 允许本机 5173/4173。

## 3. RBAC 接口

**提示词原文（节选）**

> 按五表模型写用户管理和角色管理的后端接口：用户分页（关键字、状态、角色筛选）、增删改查、启用禁用、分配多个角色；角色增删改查、给角色分配权限、查询全部权限项。所有接口用 @PreAuthorize 按权限码校验，控制器只做参数接收和返回，业务在 Service。改了角色权限要立即生效。

**对应文件**：`controller/UserController.java`、`controller/RoleController.java`、`controller/PermissionController.java`、`service/impl/UserServiceImpl.java`、`service/impl/RoleServiceImpl.java`、`service/impl/PermissionServiceImpl.java`

**我做的修改**
1. 用户按角色编码筛选用 `EXISTS` 子查询（AI 初稿用了 join，分页 count 会因重复行不准）。
2. 删除用户前增加两道检查：不能删自己、有预约记录（申请人或审批人）的用户返回 409 提示改为禁用；删除角色增加“内置角色不可删”“仍有用户使用不可删”两条规则。
3. 分配权限时先校验权限 ID 是否都存在，再整体覆盖写入；权限实时生效靠“过滤器每次查库”，而不是 AI 初稿里写的“登录时把权限写进 JWT 载荷”。
4. 禁用自己返回 400，禁用他人后其旧令牌在下一次请求即 401（过滤器检查 status），这点写进了 `README` 的验证记录。

## 4. 场地与预约业务

**提示词原文（节选）**

> 场地和预约单两个实体的完整增删改查，预约要有跨角色状态流转：普通师生提交→场地管理员审批/驳回→核销，非法跳转后端要拒并返回 409；列表要服务端分页加条件搜索；参数用 @Valid 校验；同一场地同一时段不能重复通过；普通用户只能改删自己的预约，改 URL 里的 ID 不能越权。

**对应文件**：`entity/BookingStatus.java`、`service/impl/BookingServiceImpl.java`、`service/impl/VenueServiceImpl.java`、`controller/BookingController.java`、`controller/VenueController.java`、`mapper/BookingMapper.java`

**我做的修改**
1. 状态流转表集中写在枚举 `BookingStatus.canTransition`，`changeStatus` 统一处理：先判状态机、再执行 `UPDATE ... WHERE id=? AND status=旧状态`（受影响 0 行抛 409），最后写 `booking_log`；AI 初稿是 `updateById` 直接改，存在并发覆盖风险。
2. 冲突检测从“查询列表再比对”改为 `SELECT COUNT(1)`（`BookingMapper.countConflict`），并在提交、修改、审批三处调用，审批时排除自身 ID。
3. 补了 AI 没写的业务规则：同一天连续时段、必须晚于当前时间、落在场地开放时间内、人数不超过容量、场地停用不可预约、驳回必须填原因、已通过的预约开始后不可取消。
4. 删除预约后日志依赖数据库 `ON DELETE CASCADE` 清理；查看详情/日志的越权判断抽成 `checkViewPermission`（本人或 `booking:view-all`）。

## 5. 统一返回与全局异常

**提示词原文（节选）**

> 所有接口返回 {code, message, data}，全局异常处理把业务异常、参数校验、403、404、500 都转成这个结构，不能把 Java 堆栈返回给前端；分页返回 records/total/page/size/pages。

**对应文件**：`common/Result.java`、`common/PageResult.java`、`common/BusinessException.java`、`common/GlobalExceptionHandler.java`

**我做的修改**
1. 让 `BusinessException.code` 直接作为 HTTP 状态码（400/401/403/404/409），`ResponseEntity.status(...)` 返回，避免“HTTP 200 但 body 里 code=403”这种前端难处理的写法。
2. 补 `ConstraintViolationException`（控制器 `@Min/@Max`）、`NoResourceFoundException`（404）、`HttpRequestMethodNotSupportedException`（405）三个处理器。
3. 兜底 `Exception` 处理器打日志但不带堆栈给前端；`message` 统一为“服务器内部错误，请稍后重试”。

## 6. Vue 3 演示前端

**提示词原文（节选）**

> 用 Vite + Vue 3 + vue-router + axios 写一个最小演示前端：登录注册、场地列表、我的预约（提交/取消/删除/看日志）、预约审批（通过/驳回/核销）、用户管理（启停/分配角色）、角色权限（勾选权限保存）。axios 统一带 token，401 回登录页。不用 UI 库，样式朴素一点。

**对应文件**：`frontend/index.html`、`package.json`、`vite.config.js`、`src/main.js`、`src/App.vue`、`src/store.js`、`src/api/http.js`、`src/router/index.js`、`src/views/*.vue`

**我做的修改**
1. axios 响应拦截器里排除 `/auth/login`：否则登录密码错误返回 401 会被当成“登录过期”清空状态并跳转。
2. `vite.config.js` 同时配置 `server.proxy` 与 `preview.proxy`，预览构建产物时也能联调后端。
3. 路由守卫：无 token 且非公开页回登录页；已登录访问 `/login` 回 `/bookings`。
4. 提交预约时把 `datetime-local` 的 `T` 转成后端要求的 `yyyy-MM-dd HH:mm:ss`（`toApiTime`）。
5. 按 README 的权限说明隐藏按钮（`hasPerm`），但按钮隐藏只是体验，后端仍是最终校验。

## 7. 接口自动化测试脚本

**提示词原文（节选）**

> 用 Python 标准库写 scripts/api_test.py 做 160 项以上的接口测试：注册/登录/退出后旧 token 401、无权限 403、改 ID 越权 403、状态非法跳转 409、冲突 409、参数校验 400、分页搜索、改权限即时生效（收回再恢复审批权限）、禁用用户后旧 token 401，按表格输出 PASS/FAIL。

**对应文件**：`scripts/api_test.py`、`docs/接口验证结果.txt`

**我做的修改**
1. 首轮运行 2 项失败，逐条排查后确认是脚本断言错误（“报告厅”按名称只匹配到 1 个而非 2 个；`/v3/api-docs` 返回 OpenAPI JSON 不带 code 字段），修脚本后重跑全通过，系统代码未改。
2. 时区/日期改为运行时计算（`now + timedelta(days=3/5/8/9)`），避免脚本写死日期后过期。
3. 在开头注明“运行前重置 schema.sql + data.sql”，因为脚本会注册 `tester1`，重复执行会 409。

## 8. 报告、示意图与文档

**提示词原文（节选）**

> 以桌面的期末报告模板为底板，保留封面格式和样式，把封面信息填上（郑栋泽 / 24219111323 / 24计算机科学与技术本三班 / 数据科学与人工智能学院 / 指导教师 齐鸣鸣、林依天 / 完成日期 2026年12月29日），按模板要求写摘要、Abstract、目录和 1~5 章正文、参考文献、致谢；图用中文示意图（角色功能图、架构图、ER 图、状态图、时序图、流程图），表用宋体五号。章节要对应任务书的考核点，数据和测试结果要和实际一致。

**对应文件**：`docs/report_content.py`、`docs/build_report.py`、`docs/finalize_report.py`、`docs/fix_toc.py`、`docs/diagrams/draw_diagrams.py`、报告成品 `校园场地预约系统-期末报告-郑栋泽.docx`

**我做的修改 / 踩过的坑**
1. 模板前置部分是空白段落，里面藏着一个旧的目录域（`TOC \o "1-4"`）和一个 `w:sdt` 控件；初版只删普通段落导致生成两个目录，后改为删除封面分节与前置分节之间的 `w:p` 与 `w:sdt`。
2. 封面两个 WPS 文本框（红框占位）替换文字后重复显示/溢出，改为删除图形 run、写入普通文字 run，并压缩空行避免封面溢出到第 2 页。
3. 表格列宽用固定布局，但模板 `Normal` 样式带“首行缩进 2 字符”，Word 保存时把它摊成 `w:ind w:firstLine="361"`，导致单元格文字整体右移换行；在 `fill_cell` 里同时把 `firstLineChars` 置 0 后解决。
4. 页脚 PAGE 域被模板缓存成固定值的形态，导致页码变成单个数字；改为在 Word 中重建各节页脚，只放一个 PAGE 域，封面留空。
5. 提示词里没要求、但我补的：在“已知问题”里如实写明未用 Redis、单级审批、无候选补等不足；表格编号在拆表后重排为 3-5/3-6、4-2/4-3，并同步正文引用。
6. 示意图初版字号偏小（缩放后约 5pt），我调整画布尺寸和字号重绘；ER 图字段行溢出边框，改为按边框高度自适应行距。
