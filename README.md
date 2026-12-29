# 校园场地预约系统（Vue 3 + Spring Boot 3 + MySQL）

> 课程：工业互联网应用系统后端技术（开放性考试 / 课程设计）
> 仓库：https://github.com/Zheng262/123

## 1. 项目简介

**题目名称**：校园场地预约系统设计与实现

**解决什么问题**：高校的教室、会议室、报告厅、体育场馆由多个学院和部门共享，目前不少预约仍靠线下登记、微信群接龙或表格统计，存在三个痛点：申请人不知道场地空闲与否、审批过程没有留痕、谁能改谁能批没有明确边界。本系统把「浏览场地 → 提交预约 → 管理员审批 → 活动结束核销」串成一条线上流程，并把用户、角色、权限、预约单都落到数据库里。

**目标用户**：

| 使用者 | 说明 |
| --- | --- |
| 普通师生 | 浏览场地，提交、修改、取消、删除自己的预约，查看审批进度 |
| 场地管理员 | 维护场地信息，审批（通过/驳回）与核销预约，查看全部预约与流转日志 |
| 超级管理员 | 在前两者基础上管理系统用户、角色及角色权限 |

**范围说明**：考核重点在后端，前端（Vue 3）只实现调用接口与演示所需的最小页面；所有权限、状态、参数校验均在服务端完成。

## 2. 信息表

| 姓名 | 学号 | 负责模块 | 主要文件 / 目录 |
| --- | --- | --- | --- |
| 郑栋泽 | 24219111323 | 全部（个人独立完成）：需求与数据库设计、认证与 RBAC、场地与预约业务、前端演示页、测试与文档 | `backend/src/main/java/com/wzut/venue/`（controller / service / mapper / security / config / entity / dto / vo）、`backend/src/main/resources/application.yml`、`frontend/src/`、`schema.sql`、`data.sql`、`verify.py`、`docs/`、`README.md` |

> 本项目为个人作业，上表按实际情况填写；若后续分组，请按成员补充各行。

## 3. 技术栈

| 层次 | 技术 / 组件 | 版本 | 说明 |
| --- | --- | --- | --- |
| 运行环境 | OpenJDK | 21.0.6 | 编译目标 Java 17，运行于 JDK 21 |
| 后端框架 | Spring Boot | 3.3.6 | Web MVC、自动配置、依赖管理 |
| 安全框架 | Spring Security | 6.3.5 | 过滤器链、`@PreAuthorize`、BCrypt |
| 持久层 | MyBatis-Plus | 3.5.7 | `BaseMapper`、条件构造器、分页插件 |
| 数据库 | MySQL | 26.10.0（兼容 8.0 语法） | 库名 `campus_venue`，8 张表 |
| 数据库驱动 | mysql-connector-j | 8.3.0 | JDBC |
| 连接池 | HikariCP | 5.1.0 | Spring Boot 默认 |
| 令牌 | jjwt | 0.12.5 | HS384 签名的 JWT |
| 接口文档 | springdoc-openapi | 2.6.0 | OpenAPI 3 + Swagger UI |
| 构建工具 | Apache Maven | 3.9.9 | 后端构建 |
| 前端 | Vue / Vue Router / axios / Vite | 3.5 / 4.4 / 1.7 / 5.4 | 仅演示用，六个页面 |
| 接口测试 | Python（标准库 urllib） | 3.13 | `verify.py`，167 项检查 |
| 缓存 | 未使用 Redis | — | 令牌失效改用数据库令牌版本号，见 4.4 节说明 |

## 4. 系统架构

### 4.1 系统架构图

```mermaid
flowchart TB
    subgraph B["浏览器（Vue 3 + Vue Router + axios，:5173）"]
        P1["登录 / 注册"] --- P2["场地列表"] --- P3["我的预约"] --- P4["预约审批"] --- P5["用户管理"] --- P6["角色权限"]
    end
    B -->|"HTTP / JSON，前缀 /api，Authorization: Bearer &lt;token&gt;"| F
    subgraph S["Spring Boot 3.3.6 后端（:8080，STATELESS）"]
        F["JwtAuthenticationFilter<br/>校验签名/有效期 → 用户状态与令牌版本 → 实时加载角色权限写入 SecurityContext"]
        C["Controller 层<br/>Auth / User / Role / Permission / Venue / Booking<br/>@Valid 校验、@PreAuthorize(\"hasAuthority('权限码')\")"]
        V["Service 层<br/>状态机校验 / 数据归属校验 / 时段冲突检测 / BCrypt / 事务"]
        M["Mapper 层（MyBatis-Plus）<br/>BaseMapper CRUD + 分页 + @Select 自定义 SQL"]
        F --> C --> V --> M
    end
    M -->|JDBC| DB[("MySQL campus_venue<br/>8 张表")]
    S -.-> DOC["springdoc-openapi<br/>/swagger-ui.html"]
```

### 4.2 后端分层与包结构

```
backend/src/main/java/com/wzut/venue
├── CampusVenueApplication.java     启动类（@MapperScan）
├── common/                         统一返回与异常
│   ├── Result.java                 {code, message, data}
│   ├── PageResult.java             {records, total, page, size, pages}
│   ├── BusinessException.java      业务异常（code 即 HTTP 状态码）
│   └── GlobalExceptionHandler.java 全局异常处理
├── config/
│   ├── SecurityConfig.java         过滤器链、CORS、PasswordEncoder
│   ├── MybatisPlusConfig.java      分页插件（单页最大 100 条）
│   └── OpenApiConfig.java          Swagger 配置
├── security/
│   ├── JwtUtil.java                令牌签发/解析（HS384）
│   ├── JwtAuthenticationFilter.java 认证过滤器（实时加载权限）
│   ├── LoginUser.java              当前登录用户（roles / permissions）
│   ├── RestAuthenticationEntryPoint.java 401 JSON
│   ├── RestAccessDeniedHandler.java      403 JSON
│   └── SecurityUtils.java           当前用户工具
├── entity/     SysUser / SysRole / SysPermission / SysUserRole / SysRolePermission
│               Venue / Booking / BookingLog / BookingStatus（状态机枚举）
├── mapper/     八个 BaseMapper + 自定义 @Select（权限查询、时段冲突统计）
├── dto/        请求参数对象（Bean Validation 注解）
├── vo/         返回对象（不暴露实体，不含 password）
├── service/    接口 + impl/ 五个实现（Auth / User / Role / Venue / Booking）
└── controller/ 六个控制器（RESTful，只接收参数、鉴权、返回）
```

依赖方向固定为 `Controller → Service → Mapper`，实体 `Entity` 只在本层与 Service 之间流转，接口出入参一律 DTO / VO。

### 4.3 请求、登录与权限校验流程（时序图）

```mermaid
sequenceDiagram
    autonumber
    participant B as 浏览器
    participant F as JwtAuthenticationFilter
    participant A as AuthController / AuthService
    participant D as MySQL
    participant P as @PreAuthorize 鉴权
    B->>A: POST /api/auth/login {username, password}
    A->>D: 按用户名查询 sys_user
    D-->>A: 用户记录（含 BCrypt 哈希）
    A->>A: BCrypt.matches 校验；失败统一提示「用户名或密码错误」
    A->>A: 签发 JWT：sub=userId，ver=token_version，exp=2h
    A-->>B: 200 {token, roles, permissions}
    B->>F: GET /api/bookings/all，Authorization: Bearer <token>
    F->>D: 解析签名/有效期后查询 sys_user（status、token_version）
    D-->>F: 版本一致、账号正常
    F->>D: 实时查询 用户→角色→权限 码
    D-->>F: 权限码列表
    F->>P: 写入 SecurityContext 并调用 @PreAuthorize
    P-->>B: 通过则进入 Controller；权限不足 403；令牌失效 401
```

### 4.4 令牌失效与「权限即时生效」的实现说明

- **注销**：`sys_user.token_version` 初始为 0，`POST /api/auth/logout` 执行 `token_version = token_version + 1`。过滤器每次请求都比对令牌载荷中的 `ver` 与该字段，不一致即视为失效，返回 401。未引入 Redis（任务书列为可选），令牌黑名单/版本号落在数据库里同样满足「服务端使凭证失效」。
- **权限即时生效**：JWT 载荷只放 userId 与版本号，不放权限；`JwtAuthenticationFilter` 每次请求都重新查询权限（不缓存），因此管理员在 `PUT /api/roles/{id}/permissions` 调整后，该角色用户的下一次请求即按新权限判断，无需重新登录。实测：收回 `booking:approve` 后旧令牌审批返回 403，恢复后同一令牌返回 200。

## 5. RBAC 设计

### 5.1 角色列表

| 角色编码 | 名称 | 权限数 | 权限说明 |
| --- | --- | --- | --- |
| `ADMIN` | 超级管理员 | 25 | 全部权限，含用户、角色、权限、场地、预约 |
| `APPROVER` | 场地管理员 | 13 | 场地管理 4 项 + 预约管理 9 项（含审批、驳回、核销） |
| `USER` | 普通师生 | 6 | 浏览场地；提交、修改、取消、删除本人预约；查询本人权限 |

新注册用户默认绑定 `USER`；一个用户可有多个角色（`sys_user_role` 联合唯一约束，权限取并集）。

### 5.2 角色 × 权限矩阵

| 模块 | 权限编码 | 名称 | ADMIN | APPROVER | USER |
| --- | --- | --- | :---: | :---: | :---: |
| 系统管理 | `sys:user:list` | 用户查询 | √ | | |
| 系统管理 | `sys:user:create` | 用户新增 | √ | | |
| 系统管理 | `sys:user:update` | 用户修改 | √ | | |
| 系统管理 | `sys:user:delete` | 用户删除 | √ | | |
| 系统管理 | `sys:user:assign-role` | 分配角色 | √ | | |
| 系统管理 | `sys:user:status` | 启用禁用 | √ | | |
| 系统管理 | `sys:role:list` | 角色查询 | √ | | |
| 系统管理 | `sys:role:create` | 角色新增 | √ | | |
| 系统管理 | `sys:role:update` | 角色修改 | √ | | |
| 系统管理 | `sys:role:delete` | 角色删除 | √ | | |
| 系统管理 | `sys:role:assign-permission` | 分配权限 | √ | | |
| 系统管理 | `sys:permission:list` | 权限查询 | √ | | |
| 场地管理 | `venue:list` | 场地查询 | √ | √ | √ |
| 场地管理 | `venue:create` | 场地新增 | √ | √ | |
| 场地管理 | `venue:update` | 场地修改 | √ | √ | |
| 场地管理 | `venue:delete` | 场地删除 | √ | √ | |
| 预约管理 | `booking:list` | 我的预约 | √ | √ | √ |
| 预约管理 | `booking:view-all` | 全部预约 | √ | √ | |
| 预约管理 | `booking:create` | 提交预约 | √ | √ | √ |
| 预约管理 | `booking:update` | 修改预约 | √ | √ | √ |
| 预约管理 | `booking:delete` | 删除预约 | √ | √ | √ |
| 预约管理 | `booking:cancel` | 取消预约 | √ | √ | √ |
| 预约管理 | `booking:approve` | 审批通过 | √ | √ | |
| 预约管理 | `booking:reject` | 审批驳回 | √ | √ | |
| 预约管理 | `booking:complete` | 预约核销 | √ | √ | |

权限矩阵数据在 `data.sql` 中初始化（`sys_role_permission` 共 44 条），运行期可通过角色权限接口修改。

### 5.3 权限校验在代码中的实现位置

| 校验层次 | 位置 | 作用 |
| --- | --- | --- |
| 接口级鉴权 | `controller/*Controller.java` 各方法上的 `@PreAuthorize("hasAuthority('权限码')")` | 无权限返回 403（不依赖前端隐藏按钮） |
| 权限加载 | `security/JwtAuthenticationFilter.java` + `SysPermissionMapper.selectPermCodesByUserId` | 每次请求实时查询并写入 `SecurityContext`，不缓存 |
| 令牌有效性 | `security/JwtAuthenticationFilter.java` + `JwtUtil.java` | 签名/有效期/用户状态/`token_version` 校验，失败 401 |
| 数据归属 | `service/impl/BookingServiceImpl.java` 的 `checkOwner`、`checkViewPermission` | 非本人操作返回 403；查看他人预约需 `booking:view-all` |
| 状态机 | `entity/BookingStatus.java` 的 `canTransition` 与 `BookingServiceImpl.changeStatus` | 非法状态跳转返回 409，并用 `WHERE status=旧状态` 防并发 |
| 参数校验 | `dto/*Request.java`（`@Valid` + Bean Validation）、控制器分页参数（`@Min/@Max`） | 不合法返回 400 |
| 统一异常 | `common/GlobalExceptionHandler.java`、`RestAuthenticationEntryPoint`、`RestAccessDeniedHandler` | 统一 `{code, message, data}`，不返回堆栈 |

## 6. 数据库设计

### 6.1 ER 图

```mermaid
erDiagram
    SYS_USER ||--o{ SYS_USER_ROLE : "拥有"
    SYS_ROLE ||--o{ SYS_USER_ROLE : "被分配"
    SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : "配置"
    SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : "被授予"
    VENUE ||--o{ BOOKING : "被预约"
    SYS_USER ||--o{ BOOKING : "申请人"
    SYS_USER ||--o{ BOOKING : "审批人"
    BOOKING ||--o{ BOOKING_LOG : "流转记录"

    SYS_USER { bigint id PK
        varchar username UK
        varchar password "BCrypt"
        varchar nickname
        tinyint status
        int token_version
    }
    SYS_ROLE { bigint id PK
        varchar code UK
        varchar name
    }
    SYS_PERMISSION { bigint id PK
        varchar code UK
        varchar name
        varchar module
    }
    SYS_USER_ROLE { bigint id PK
        bigint user_id FK
        bigint role_id FK
    }
    SYS_ROLE_PERMISSION { bigint id PK
        bigint role_id FK
        bigint permission_id FK
    }
    VENUE { bigint id PK
        varchar code UK
        varchar name
        varchar category
        int capacity
        time open_time
        time close_time
        tinyint status
    }
    BOOKING { bigint id PK
        varchar booking_no UK
        bigint venue_id FK
        bigint applicant_id FK
        bigint approver_id FK
        datetime start_time
        datetime end_time
        varchar status
    }
    BOOKING_LOG { bigint id PK
        bigint booking_id FK
        varchar action
        varchar from_status
        varchar to_status
    }
```

### 6.2 每张表的用途

| 表名 | 中文 | 用途 |
| --- | --- | --- |
| `sys_user` | 用户表 | 登录名（唯一）、BCrypt 密码、姓名、邮箱、手机、启用状态、令牌版本号、时间戳 |
| `sys_role` | 角色表 | 角色编码（唯一）、名称、说明，内置 ADMIN / APPROVER / USER |
| `sys_permission` | 权限表 | 权限码（唯一）、名称、所属模块、说明，一条记录对应一个接口操作 |
| `sys_user_role` | 用户-角色 | 多对多关联，`uk(user_id, role_id)` |
| `sys_role_permission` | 角色-权限 | 多对多关联，`uk(role_id, permission_id)` |
| `venue` | 场地表 | 编号（唯一）、名称、类别、楼栋、容纳人数、每日开放时段、可用状态、说明 |
| `booking` | 预约单表 | 单号（唯一）、场地、申请人、标题、用途、起止时间、人数、状态、审批人/意见/时间 |
| `booking_log` | 流转日志 | 预约单每次状态变化的动作、操作人、前后状态、备注，随预约单级联删除 |

建表脚本 `schema.sql`（8 张表、外键、唯一约束、`CHECK` 约束、`created_at/updated_at`），种子数据脚本 `data.sql`（3 角色、25 权限、44 条角色权限、4 个用户、6 个场地、6 张预约单、12 条流转日志）。

## 7. 功能清单

### 7.1 按角色

**普通师生（USER）**
- 注册（用户名唯一、密码 ≥6 位含字母数字、BCrypt 存储）、登录、退出登录、查看本人角色与权限
- 分页浏览与搜索场地；提交预约；修改本人待审批预约；取消（待审批或已通过且未开始）；删除（待审批/已驳回/已取消）；查看本人预约与流转日志

**场地管理员（APPROVER）**
- 具备普通师生的全部功能（管理自己的预约）
- 新增、修改、启用/停用、删除场地（存在预约记录的场地禁止删除）
- 分页查看全部预约、按状态/关键字筛选；审批通过、驳回（须填原因）、核销；查看任意预约的流转日志

**超级管理员（ADMIN）**
- 具备场地管理员的全部功能
- 分页查询用户、按关键字/状态/角色筛选；新增、修改、删除用户；启用/禁用；给用户分配多个角色
- 查询角色（含已分配权限）、新增/修改/删除角色、给角色分配权限（即时生效）；查询全部权限项

### 7.2 已知问题与未完成项（如实说明）

1. **缓存未使用**：任务书将 Redis 列为可选，本项目用 `sys_user.token_version` 实现令牌失效与权限实时加载，未引入 Redis；代价是同一用户在其他设备上的登录会随退出一起失效，同时每次请求多一次权限查询。
2. **未做令牌黑名单**：按令牌 ID 精确注销（仅让当前设备退出）未实现。
3. **审批为单级**：一个预约单只经过场地管理员一次审批，未实现多级审批或按场地类别路由审批人。
4. **未做改期/候补**：不支持“改期”“候补排队”“审批前推荐空闲时段”。
5. **前端仅演示**：只做了菜单/按钮级显示控制与四个业务页面的基本操作，未做表单校验提示美化、未做响应式布局；权限判断仍以后端为准。
6. **测试以接口自动化脚本为主**：`verify.py` 覆盖 167 项，没有独立的 JUnit 单元测试类；脚本运行前需先重置库表（见第 9 节）。
7. **时间规则**：预约必须在同一天内且晚于当前时间；对跨天活动不支持。

## 8. 接口文档

- **Swagger UI**：启动后端后访问 <http://localhost:8080/swagger-ui.html>，点击右上角 **Authorize**，粘贴登录接口返回的 `token` 即可调试需要权限的接口。
- **OpenAPI JSON**：<http://localhost:8080/v3/api-docs>
- **完整接口清单**（34 个接口，含请求/响应示例）：见 [`docs/API.md`](docs/API.md)。
- **其他文档**：`docs/权限.md`（角色权限矩阵）、`docs/演示.md`（课堂演示与答辩提纲）、`docs/验收.md`（验收步骤）、`docs/test.txt`（回归脚本输出记录）、`docs/prompts.md`（AI 使用说明与核心提示词）。

| 模块 | 方法与路径（前缀 `/api`） |
| --- | --- |
| 认证 | `POST /auth/register`、`POST /auth/login`、`POST /auth/logout`、`GET /auth/me` |
| 用户 | `GET /users`、`GET /users/{id}`、`POST /users`、`PUT /users/{id}`、`DELETE /users/{id}`、`PUT /users/{id}/status`、`PUT /users/{id}/roles` |
| 角色 | `GET /roles`、`GET /roles/{id}`、`POST /roles`、`PUT /roles/{id}`、`DELETE /roles/{id}`、`PUT /roles/{id}/permissions` |
| 权限 | `GET /permissions` |
| 场地 | `GET /venues`、`GET /venues/{id}`、`POST /venues`、`PUT /venues/{id}`、`DELETE /venues/{id}` |
| 预约 | `GET /bookings`、`GET /bookings/all`、`GET /bookings/{id}`、`GET /bookings/{id}/logs`、`POST /bookings`、`PUT /bookings/{id}`、`DELETE /bookings/{id}`、`PUT /bookings/{id}/cancel`、`PUT /bookings/{id}/approve`、`PUT /bookings/{id}/reject`、`PUT /bookings/{id}/complete` |

**统一返回格式**：`{ "code": 200, "message": "success", "data": ... }`；错误时 `code` 与 HTTP 状态码一致（400 参数/业务校验失败、401 未认证或令牌失效、403 无权限、404 资源不存在、409 状态或资源冲突、500 服务器内部错误）。

## 9. 本地运行步骤

分步图文式说明另见根目录 [`项目打开与运行说明.txt`](项目打开与运行说明.txt)，与本节内容一致，可直接发给评阅人。

环境要求：JDK 17 及以上（实测 21）、Maven 3.6 及以上（实测 3.9.9）、MySQL 8.0 及以上（实测 26.10）、Node.js 18 及以上（实测 22）。前端可选。

### 9.1 建库（约 1 分钟）

```bash
# 在项目根目录执行；root 密码按你本机实际情况替换 -p 后的输入
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 < schema.sql
mysql -h127.0.0.1 -P3306 -uroot -p --default-character-set=utf8mb4 < data.sql
# 或者在 mysql 提示符内执行 source init.sql（依次加载上面两个脚本）
# 注意：MySQL 8.4 及以上版本客户端默认关闭 source 等本地命令，需用 mysql --commands 进入提示符；
#       本机实测 MySQL 26.10 使用 mysql --commands -u root -p 后执行 source init.sql 成功（8 张表，4 用户）。
```

- `schema.sql` 会创建数据库 `campus_venue`、应用账号 `venue / venue123`（**需要执行账号有 CREATE USER 权限**）并重建 8 张表；若无法创建账号，可跳过脚本第 0 步，把 `application.yml` 的 `DB_USERNAME / DB_PASSWORD` 改为本机可用账号。
- `data.sql` 写入种子数据，可重复执行（先执行 `schema.sql` 即可清空重来）。

### 9.2 启动后端（约 2 分钟，首次需下载依赖）

```bash
cd backend
mvn spring-boot:run
# 或者打包后运行：
mvn -DskipTests package && java -jar target/campus-venue-backend.jar
```

看到 `Started CampusVenueApplication ... Tomcat started on port 8080` 即成功。若使用环境变量覆盖数据库账号：`DB_USERNAME=root DB_PASSWORD=你的密码 mvn spring-boot:run`。

> IDEA 中直接打开 `backend/pom.xml` 作为 Maven 项目，运行 `CampusVenueApplication` 也可以；IDEA 自带 Maven 与 JDK，无需单独安装。

### 9.3 启动前端（约 2 分钟）

```bash
cd frontend
npm install
npm run dev        # 浏览器打开 http://localhost:5173
```

前端开发服务器把 `/api` 代理到 `http://localhost:8080`。

### 9.4 验证（可选，约 1 分钟）

```bash
python verify.py   # 需 Python 3.8+，无需第三方包
```

脚本对 167 项接口行为逐项断言（认证、RBAC、越权、状态流转、参数校验、分页搜索、异常处理），结果打印成表格。**运行前请先重新执行 `schema.sql` 与 `data.sql`**，否则重复注册的用户会返回 409 导致前几项断言不成立。最近一次运行结果为 167 项全部通过，记录见 `docs/test.txt`。

## 10. 演示账号

| 角色 | 用户名 | 密码 | 说明 |
| --- | --- | --- | --- |
| 超级管理员 | `admin` | `123456` | 全部权限 |
| 场地管理员 | `approver` | `123456` | 陈老师，可审批/驳回/核销 |
| 普通师生 | `student` | `123456` | 林晨，有 6 张预约单中的若干条 |
| 普通师生 | `student2` | `123456` | 周悦，用于演示「不能操作他人数据」 |

以上密码在库中均为 BCrypt 哈希，`data.sql` 中不存明文。注册接口 (POST /api/auth/register) 每次重置后也可再测一次新用户。

## 11. 第三方代码声明

- 未使用若依（RuoYi）、JeecgBoot、Pig 等任何现成全栈后台脚手架，权限、登录、业务代码均为自行编写。
- 仅使用以下开源库/框架作为依赖：Spring Boot、Spring Security、MyBatis-Plus、mysql-connector-j、jjwt、springdoc-openapi、Lombok、Vue、Vue Router、axios、Vite（版本见 `backend/pom.xml`、`frontend/package.json`）。
- 报告与示意图中的中文字体为系统自带微软雅黑（仅用于绘图脚本 `docs/diagrams/draw_diagrams.py`，生成后为 PNG，不随仓库分发字体文件）。
- 模板：报告格式沿用教务处《期末报告模板.docx》。

## 12. AI 使用说明与核心提示词

使用了对话式 AI 编码助手（WorkBuddy / DeepSeek-V4.1-Flash）辅助完成：SQL 脚本初稿、实体与 DTO/VO、控制器与服务层骨架、前端页面骨架、接口测试脚本、README/报告文字与示意图绘制脚本。**所有生成内容均在本地实际编译、建库、启动并用 `verify.py` 逐项验证后修改定稿**。

完整的提示词原文（含每条对应的代码文件与我的修改说明）见 [`docs/prompts.md`](docs/prompts.md)。
