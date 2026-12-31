# 团队项目管理系统

基于 Spring Boot 3 和 Vue 3 的前后端分离项目管理系统，是毕业设计《基于 Spring Boot + Vue 的团队项目管理系统设计与实现》的配套实现。系统面向学生小组和小型团队，以「团队 → 项目 → 任务」为主线，把成员协作、任务流转、进度统计和临期预警连接起来。

本文档合并了原 `docs/` 下的模块说明，并按使用者的阅读顺序重新组织：先说明系统做什么、如何运行，再介绍权限、业务规则、数据结构和接口。前端代码在仓库根目录的 [`tpm-web/`](../tpm-web/) 中。

## 一、功能概览

| 领域 | 能力 |
| --- | --- |
| 账号与认证 | 注册、登录、获取当前用户、修改密码、退出；BCrypt 保存密码，JWT 完成无状态认证 |
| 团队管理 | 创建团队、凭邀请码加入、查看成员、移除成员、退出、转让负责人、解散团队 |
| 项目管理 | 创建、查看、修改、删除项目；按团队或状态筛选；管理项目成员和项目状态 |
| 任务协作 | 任务增删改查、优先级、负责人、截止时间、三态看板、我的任务、评论、操作历史 |
| 统计与预警 | 项目统计、成员负载、团队统计；项目 / 团队 / 个人三个视角的逾期与临期预警；预警阈值可配置 |
| 前端界面 | 12 个页面，覆盖登录、工作台、团队、项目、任务、预警、个人中心及管理端 |
| 系统维护（扩展） | 管理员维护账号、分配系统角色、查看运行状态、修改运行期配置；不参与团队业务 |

任务负责人和项目创建人可以在「我的任务」「预警中心」以及项目详情中编辑任务，不必绕回其他页面。顶栏预警铃铛也使用同一份预警数据：进入页面、写操作完成或轮询时都会刷新，不需要手动刷新页面。

## 二、技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.3、Spring Security、JWT、MyBatis-Plus 3.5、MySQL 8、Maven |
| 前端 | Vue 3、Vue Router、Pinia、Element Plus、ECharts、Axios、Vite |

## 三、目录结构

```text
仓库根目录/
├── team-project-management/          # Spring Boot 后端
│   ├── database/init.sql             # 建库、11 张表、初始账号和配置
│   ├── src/main/java/com/example/tpm/
│   │   ├── common/ config/          # 统一响应、异常处理、安全与 MyBatis 配置
│   │   ├── controller/ dto/ vo/     # 接口、入参和出参
│   │   ├── entity/ mapper/ service/ # 实体、数据访问和业务逻辑
│   │   └── security/                # JWT、用户认证信息、过滤器、401/403 处理
│   ├── src/main/resources/          # application.yml、MyBatis XML
│   ├── src/test/                    # Spring 上下文与权限回归测试
│   └── README.md                     # 本文档
└── tpm-web/                          # Vue 3 前端
    ├── src/api/                      # Axios 封装与接口定义
    ├── src/components/               # 图表、任务表单、任务详情抽屉
    ├── src/layouts/ router/ stores/  # 页面骨架、路由守卫、登录与预警状态
    ├── src/utils/ styles/            # 状态字典、预警事件、全局样式
    ├── src/views/                    # 12 个页面
    └── vite.config.js                # 开发代理：/api → http://localhost:8080
```

## 四、快速开始

以下命令默认在仓库根目录执行。需要 JDK 17+、Maven 3.9+、MySQL 8+、Node.js 18+。

### 1. 初始化数据库

`init.sql` 会创建数据库 `tpm`、11 张表，以及初始角色、演示账号和系统配置。

在 cmd 中执行（`<` 文件重定向在 cmd 中最直接）：

```bat
cd team-project-management\database
mysql -uroot -p --default-character-set=utf8mb4 < init.sql
```

也可以使用 Navicat、DataGrip 等工具按 UTF-8 导入。重复执行脚本会补齐初始数据，但不会覆盖已有的系统配置值。

### 2. 配置数据库和密钥

后端默认连接 `localhost:3306/tpm`。连接信息和 JWT 密钥可以通过环境变量覆盖：

| 环境变量 | 本地默认值 | 说明 |
| --- | --- | --- |
| `TPM_DB_USERNAME` | `root` | 数据库账号 |
| `TPM_DB_PASSWORD` | `root` | 数据库密码 |
| `TPM_JWT_SECRET` | `application.yml` 中的演示密钥 | 生产环境必须替换 |

配置文件是 `src/main/resources/application.yml`。其中数据库口令和 JWT 默认密钥只供本地演示使用。

### 3. 启动后端

```powershell
cd team-project-management
mvn -DskipTests clean package
java -jar target\tpm.jar
```

也可以直接用 `mvn spring-boot:run` 启动。默认地址为 `http://localhost:8080`，健康检查：

```powershell
curl http://localhost:8080/api/health/ping
```

### 4. 启动前端

另开一个终端，在仓库根目录执行：

```powershell
cd tpm-web
npm install
npm run dev
```

浏览器访问 `http://127.0.0.1:5173`。开发服务器会把 `/api` 请求代理到 `http://localhost:8080`，因此联调时不需要改跨域配置。生产构建使用 `npm run build`，产物在 `tpm-web/dist/`；使用 history 路由部署时，Web 服务器需要把未知路径回退到 `index.html`，并把 `/api/` 反向代理到后端。

### 5. 初始账号

| 账号 | 密码 | 系统角色 | 登录后的界面 |
| --- | --- | --- | --- |
| `admin` | `123456` | `ADMIN` | 管理端的账号管理、系统配置与监控 |
| `zhangsan` | `123456` | `USER` | 普通用户的协作界面 |

管理员是系统维护角色，不参与团队协作。体验建团队、邀请成员等流程时，可以注册新的普通用户；需要第二个协作账号时，注册另一个用户名即可。演示前请修改初始密码和密钥。

## 五、角色与权限

系统把「能否进入管理端」和「能操作哪个团队、项目」分成两套概念。

| 概念 | 存放位置 | 取值 |
| --- | --- | --- |
| 系统角色 | `sys_role`、`sys_user_role` | `ADMIN`（系统管理员）、`USER`（普通用户） |
| 团队身份 | `team_member.member_role` | `OWNER`（负责人）、`MEMBER`（成员） |
| 项目身份 | `project_member.member_role` | `MANAGER`（项目经理）、`MEMBER`（成员） |

- **数据边界由成员关系决定。** 用户只能访问自己所在的团队和项目；管理员也不能通过管理接口读取或修改团队、项目、任务数据。管理端只有账号、系统角色、配置和运行状态四类能力。
- **团队负责人**可以修改团队信息、移除成员、转让负责人和解散团队；普通成员可以查看团队并主动退出，不能移除别人。负责人不能直接退出，必须先转让或解散团队。团队成员可以创建项目，项目创建者成为该项目的 `MANAGER`。
- **项目负责人和团队负责人**可以管理项目的基本信息、状态、成员和删除操作。项目成员可以查看项目、创建任务和评论。
- **任务权限单独收紧。** 项目负责人、任务创建人和任务负责人可以修改任务内容、优先级和截止时间，并推进状态；改派负责人和删除任务只允许项目负责人或任务创建人。任务负责人必须是项目成员。其他项目成员可以查看、创建任务和评论，但不能修改已有任务。
- **管理员保护。** 管理员不能停用自己，也不能修改自己的系统角色；最后一个可用管理员受保护。账号被停用后，已有 JWT 在下一个请求即失效；系统角色变更也立即生效。

后端在 `SecurityConfig` 和控制器/服务方法上做最终校验，前端根据角色隐藏按钮只是体验优化，不承担安全边界。

## 六、核心业务规则

### 团队与项目

- 邀请码为 8 位，字符集排除了易混淆的 `I`、`O`、`0`、`1`，使用安全随机数生成；加入时校验邀请码，已是成员不能重复加入。
- 项目状态有 `PLANNING`、`IN_PROGRESS`、`FINISHED`、`ARCHIVED` 四种，接口允许在合法取值之间回退；创建项目时可指定起止日期，结束日期不能早于开始日期。
- `team_member`、`project_member` 采用物理删除：唯一索引 `(team_id, user_id)`、`(project_id, user_id)` 记录成员关系，被移除后可以再次加入。其他业务表使用 `deleted` 逻辑删除。
- 删除项目和解散团队在事务中清理下级数据。删除项目会清理评论、历史、任务、项目成员和项目；解散团队还会清理团队下所有项目及其任务子记录。评论、任务、项目按逻辑删除处理，历史与成员关系物理清理，避免留下孤立数据。

### 任务

- 状态为 `TODO`（待处理）、`DOING`（进行中）、`DONE`（已完成），可以向前推进，也允许重新打开；改为 `DONE` 时写入完成时间，重新打开时清空。
- 优先级为 `HIGH`、`MEDIUM`、`LOW`。负责人和截止时间可以为空，分别表示待认领和不设截止期限。
- 创建、修改、改状态、改负责人和评论都会写入任务历史，便于追溯。
- 修改任务字段或重新打开任务时，需要显式清空可能为 `NULL` 的列，避免 MyBatis-Plus 默认忽略 `null` 字段而留下旧值。

### 统计与预警

统计不单独建预警流水表，每次请求都从项目、成员和任务数据实时聚合。这样统计和任务列表保持一致，也不会有已删除任务残留的预警记录。完成率保留两位小数，任务数为 0 时返回 `0.00`；项目剩余天数按结束日期与当前日期计算，未填写结束日期时为空。

预警只关注**未完成且有截止时间**的任务：

- **逾期**：`status <> 'DONE'` 且 `due_date < NOW()`。
- **临期**：`status <> 'DONE'`、`due_date >= NOW()`，且距截止时间不超过阈值。默认阈值是 24 小时。

逾期和临期互斥；已完成或没有截止时间的任务不进入预警。接口返回 `warningType`（`OVERDUE` 或 `DUE_SOON`）和 `remainHours`，按截止时间升序排列。项目、团队、个人预警与任务卡片、看板、统计共用同一套判断口径。

阈值保存在 `sys_config` 的 `warning.threshold.hours`，范围为 1～720 小时。每次计算时读取，管理员修改后下一个请求即生效，无需重启。数据库缺少该项或值非法时，回退到 `application.yml` 中的 `tpm.warning-threshold-hours`（默认 24）。

前端在任务、成员、项目、团队发生变化或阈值调整后立即刷新顶栏预警计数；页面重新获得焦点、切换路由和可见状态下每 30 秒也会刷新。顶栏数字取个人预警接口的长度，并用请求序号避免慢请求覆盖新结果。

### 系统维护（扩展能力）

管理员端的运行期配置有三项：`warning.threshold.hours`、`task.default.page.size`（1～100）和 `system.notice`。账号管理支持按用户名、姓名、邮箱和状态查询，支持启停和重置密码；密码重置为初始密码 `123456`，数据库仍只保存 BCrypt 哈希。角色管理只允许 `ADMIN` / `USER`，每次变更先清理再写入用户角色关联，确保一个账号只有一个系统角色。

## 七、数据库设计

完整字段、索引和初始化数据以 [`database/init.sql`](database/init.sql) 为准。主要表如下：

| 表 | 用途 | 关键关系或取值 |
| --- | --- | --- |
| `sys_user` | 用户账号 | `username` 唯一；`status` 为 1 启用、0 停用 |
| `sys_role` | 系统角色 | `role_code` 唯一：`ADMIN`、`USER` |
| `sys_user_role` | 用户与系统角色关联 | 唯一约束 `(user_id, role_id)` |
| `team` | 团队 | `owner_id`；唯一邀请码 `invite_code` |
| `team_member` | 团队成员 | 唯一约束 `(team_id, user_id)`；身份 `OWNER` / `MEMBER` |
| `project` | 项目 | 所属 `team_id`；`owner_id`；状态 `PLANNING` / `IN_PROGRESS` / `FINISHED` / `ARCHIVED` |
| `project_member` | 项目成员 | 唯一约束 `(project_id, user_id)`；身份 `MANAGER` / `MEMBER` |
| `task` | 任务 | 所属 `project_id`、负责人 `assignee_id`、创建人 `creator_id`；状态 `TODO` / `DOING` / `DONE`；优先级 `HIGH` / `MEDIUM` / `LOW`；`complete_time` |
| `task_history` | 任务操作历史 | 操作人、动作、字段旧值和新值；只追加 |
| `task_comment` | 任务评论 | 所属 `task_id`、评论人 `user_id` |
| `sys_config` | 系统配置 | `config_key` 唯一；保存预警阈值、默认分页和公告 |

`task` 上有 `(status, due_date)` 索引用于预警查询，任务查询另有项目、负责人索引。业务表的时间字段由 MySQL 维护，前端统一按 `Asia/Shanghai` 本地时间处理。

## 八、接口说明

所有接口返回统一结构：

```json
{ "code": 200, "message": "操作成功", "data": {} }
```

业务校验失败通常返回 HTTP 200 和业务码（400 / 401 / 403 / 404 / 500）；Spring Security 拦截的未登录和无权限请求返回 HTTP 401 / 403。除注册、登录和健康检查等公开接口外，请求头使用 `Authorization: Bearer <token>`。JWT 默认有效期为 120 分钟。

下表共 58 个接口，路径中的 `{...}` 为路径变量；列表接口的筛选参数以源码或下方说明为准。

| 分组 | 接口 |
| --- | --- |
| 健康与示例 | `GET /api/health/ping`、`GET /api/health/db`、`GET /api/demo/{success,business-error,unauthorized,param,system-error,admin-only}` |
| 认证（5） | `POST /api/auth/register`、`POST /api/auth/login`、`GET /api/auth/me`、`POST /api/auth/logout`、`PUT /api/auth/password` |
| 团队（9） | `POST /api/teams`、`GET /api/teams`、`POST /api/teams/join`、`GET /api/teams/{teamId}`、`PUT /api/teams/{teamId}`、`DELETE /api/teams/{teamId}`、`GET /api/teams/{teamId}/members`、`DELETE /api/teams/{teamId}/members/{userId}`、`POST /api/teams/{teamId}/transfer-owner` |
| 项目（9） | `POST /api/projects`、`GET /api/projects`、`GET /api/projects/{projectId}`、`PUT /api/projects/{projectId}`、`DELETE /api/projects/{projectId}`、`PUT /api/projects/{projectId}/status`、`GET /api/projects/{projectId}/members`、`POST /api/projects/{projectId}/members`、`DELETE /api/projects/{projectId}/members/{userId}` |
| 任务（13） | `POST /api/tasks`、`GET /api/tasks`、`GET /api/tasks/my`、`GET /api/tasks/board`、`GET /api/tasks/{taskId}`、`PUT /api/tasks/{taskId}`、`PUT /api/tasks/{taskId}/status`、`PUT /api/tasks/{taskId}/assignee`、`DELETE /api/tasks/{taskId}`、`GET /api/tasks/{taskId}/history`、`GET /api/tasks/{taskId}/comments`、`POST /api/tasks/{taskId}/comments`、`DELETE /api/tasks/{taskId}/comments/{commentId}` |
| 统计（3） | `GET /api/stats/project/{projectId}`、`GET /api/stats/project/{projectId}/members`、`GET /api/stats/team/{teamId}` |
| 预警（3） | `GET /api/warnings/project/{projectId}`、`GET /api/warnings/team/{teamId}`、`GET /api/warnings/my` |
| 系统维护（8） | `GET /api/admin/users`、`PUT /api/admin/users/{userId}/status`、`PUT /api/admin/users/{userId}/reset-password`、`PUT /api/admin/users/{userId}/role`、`GET /api/admin/roles`、`GET /api/admin/system/status`、`GET /api/admin/config`、`PUT /api/admin/config` |

补充约定：

- 任务列表支持 `projectId`、`status`、`assigneeId` 筛选；`/api/tasks/my` 只返回当前用户负责的任务，支持 `status`；`/api/tasks/board` 返回 `TODO` / `DOING` / `DONE` 三个数组，空列也存在。
- 创建和修改任务接受 `dueDate` 为 `yyyy-MM-dd HH:mm:ss` 或 ISO 本地时间。不要传带 `Z` 的 UTC 时间，否则可能偏移 8 小时。
- 统计接口要求调用者是相应项目或团队的成员；`/api/admin/**` 只允许 `ADMIN`。管理端的分页 `size` 最大为 100。
- 修改系统配置的请求体为 `{ "configKey": "...", "configValue": "..." }`；只有合法配置键和值才能保存。

## 九、前端页面与实现

| 路由 | 页面 | 主要内容 |
| --- | --- | --- |
| `/login`、`/register` | 登录、注册 | 表单校验、登录后跳回原页面 |
| `/` | 工作台 | 我的待办、逾期和临期提醒、参与的项目、近 7 天完成趋势 |
| `/teams`、`/teams/:id` | 团队列表、团队详情 | 邀请码、成员、转让、解散、团队项目 |
| `/projects`、`/projects/:id` | 项目列表、项目详情 | 项目筛选与维护；项目详情含看板、任务列表、成员、统计分析四个页签 |
| `/my-tasks` | 我的任务 | 按状态和逾期筛选、推进状态、直接编辑任务 |
| `/warnings` | 预警中心 | 我的预警、团队预警、直接编辑任务 |
| `/profile` | 个人中心 | 个人资料、修改密码、协作概览 |
| `/admin/users`、`/admin/system` | 账号管理、系统配置与监控 | 仅管理员可见 |

前端只保存令牌和当前用户到 Pinia / `localStorage`；Axios 拦截器统一注入 Bearer 令牌、解包统一响应并处理 401 跳转登录。页面通过 `api/index.js` 调用后端，不直接拼接请求地址。状态字典集中在 `utils/format.js`，图表统一使用 `BaseChart.vue`（ECharts + `ResizeObserver`）。

管理员和普通用户使用两套互斥的导航：管理员登录后进入 `/admin/users`，不显示业务菜单和预警铃铛，手输业务地址会被路由守卫送回管理页；后端仍独立做权限校验。任务表单组件 `TaskFormDialog.vue` 由项目详情、「我的任务」和「预警中心」复用，三个入口的字段和权限保持一致。

## 十、验证记录与已知边界

本项目做过的验证：

- 后端使用本地 MySQL 实际启动，按认证、团队、项目、任务、统计预警和管理员等场景执行了接口用例，覆盖正常流程、越权、参数错误、级联删除和阈值变化。
- `mvn test` 的 Spring 上下文与权限回归测试共 9 项通过，包括任务负责人可编辑核心字段但不能改派或删除他人任务、移出项目成员后的任务权限、删除项目和解散团队时的级联清理等。
- 前端通过 Vite 生产构建和页面脚本/模板编译校验，接口调用与 `api/index.js` 中的定义逐项对照；主要业务页面经过人工点击验证。

目前没有浏览器端自动化 E2E 测试，升级依赖或修改页面后仍建议按「登录 → 建团队 → 入队 → 建项目 → 建任务 → 推进 → 查看统计与预警」的路径手工回归一次。

部署和答辩前需要知道：

- 默认数据库账号、密码和 JWT 密钥只适合本地演示，必须通过环境变量替换并修改演示账号密码。
- 退出登录主要是清理浏览器端令牌。JWT 无服务端黑名单，修改密码不会使已签发的旧令牌立刻失效；账号停用或系统角色变更会在下一次请求生效。
- 管理员重置密码后返回固定的初始密码 `123456`，生产环境宜改成一次性随机口令并要求首次登录修改。
- 预警是站内展示，不发送短信或邮件；阈值修改和任务变更立即影响查询结果。
- 本系统的业务数据以成员关系隔离，管理员不提供「查看所有团队 / 项目 / 任务」的能力，这是有意的权限边界。

## 十一、常见问题

| 现象 | 排查方向 |
| --- | --- |
| 启动时报数据库连接失败或 `Unknown database` | 确认已执行 `init.sql`，MySQL 已启动，并核对 `TPM_DB_USERNAME` / `TPM_DB_PASSWORD` |
| 登录 401 或提示账号停用 | 确认使用初始密码或重置后的密码；被停用账号需管理员在管理端启用 |
| 普通用户访问管理接口 403 | `/api/admin/**` 需要 `ADMIN` 系统角色，普通业务身份不等同于管理员 |
| 前端接口 401 或全部 404 | 先确认后端运行在 8080 且健康检查通过；检查令牌是否过期 |
| 导入 SQL 时中文乱码 | 使用 `--default-character-set=utf8mb4`，并在 cmd 中用文件重定向导入 |
| 刷新页面出现 404 | history 模式需要 Web 服务器回退到 `index.html` |
| 看板或统计图不显示 | 检查图表容器是否有宽高；隐藏页签在激活后再初始化或重绘 |
| 截止时间相差 8 小时 | 递交本地时间字符串，不要传带 `Z` 的 UTC 时间 |
| `mvn` 无法识别 | 检查 `JAVA_HOME`、Maven `bin` 是否在 `PATH` 中，确认使用 JDK 17+ |
