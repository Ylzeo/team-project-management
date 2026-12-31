# 团队项目管理系统（前后端全模块已完成）

> 毕业设计《基于 Spring Boot + Vue 的团队项目管理系统设计与实现》。
> 后端技术栈：Spring Boot 3.3.5 + MyBatis-Plus 3.5.7 + Spring Security + JWT + MySQL 8.0 + Maven 3.9.16 + JDK 17。
> 前端技术栈：Vue 3.5 + Vite 6 + Element Plus 2.9 + Pinia + ECharts 5.5 + Axios。
> 当前状态：**八个模块（七个后端 + 一个前端）全部完成**，共 11 张表、58 个接口、12 个页面。后端逐条实机验证；前端 12 个页面全部通过模板与脚本编译校验（其中 11 个页面此前实测过生产构建）。

---

## 一、模块进度

| 模块 | 内容 | 表 | 接口 | 状态 |
| --- | --- | --- | --- | --- |
| 一 | 项目基础搭建（统一响应、全局异常、健康检查、数据库连通） | 3 | 7 | ✅ 实测通过 |
| 二 | 用户认证与权限管理（注册/登录/JWT/角色） | 3 | 6 | ✅ 实测通过 |
| 三 | 团队管理（邀请码入队、成员管理、转让负责人） | 2 | 9 | ✅ 实测通过 |
| 四 | 项目管理（项目 CRUD、项目成员、状态流转） | 2 | 9 | ✅ 实测通过 |
| 五 | 任务管理（任务 CRUD、三态看板、历史、评论） | 3 | 13 | ✅ 实测通过 |
| 六 | 统计分析与进度预警（项目/成员/团队统计、三类预警） | 0（复用） | 6 | ✅ 实测通过 |
| 七 | 前端（Vue 3 + Element Plus，12 个页面、7 组接口封装） | 0 | 调用 45 个后端接口 | ✅ 构建/编译校验通过 |
| 八 | 系统管理员（账号维护、角色管理、系统配置、运行状态） | 1 | 8 | ✅ 实测通过 |

各模块的详细设计见 `docs/` 目录：

- `docs/模块二-用户认证与权限管理.md`
- `docs/模块三-团队管理.md`
- `docs/模块四-项目管理.md`
- `docs/模块五-任务管理.md`
- `docs/模块六-统计分析与进度预警.md`
- `docs/模块七-前端实现.md`（前端工程在仓库根目录的 `tpm-web/`）
- `docs/模块八-系统管理员.md`

---

## 二、目录结构

后端与前端是两个并列目录，各自独立启动：

```
仓库根目录/
├── team-project-management/         # 后端（Spring Boot）
│   ├── pom.xml
│   ├── README.md
│   ├── database/
│   │   └── init.sql                 # 建库建表 + 初始化数据（可重复执行）
│   ├── docs/                        # 各模块设计文档（可直接改写进论文）
│   └── src/
│       ├── main/
│       │   ├── java/com/example/tpm/
│       │   │   ├── TpmApplication.java
│       │   │   ├── common/              # Result、ResultCode
│       │   │   ├── config/              # CorsConfig、MybatisPlusConfig、SecurityConfig
│       │   │   ├── controller/          # Auth/Team/Project/Task/Stats/Warning/Admin/Health/Demo
│       │   │   ├── dto/                 # 入参对象（record + 校验注解）
│       │   │   ├── entity/              # 11 张表对应实体
│       │   │   ├── exception/           # BusinessException、GlobalExceptionHandler
│       │   │   ├── mapper/              # MyBatis-Plus Mapper + 自定义 SQL
│       │   │   ├── security/            # JWT、UserDetails、过滤器、401/403 处理器
│       │   │   ├── service/             # 业务接口与实现
│       │   │   └── vo/                  # 出参对象（不含密码）
│       │   └── resources/
│       │       ├── application.yml
│       │       └── mapper/              # Team/Project/Task/Stats 的 XML
│       └── test/java/com/example/tpm/
│           └── TpmApplicationTests.java
│
└── tpm-web/                         # 前端（Vue 3 + Vite）
    ├── index.html
    ├── package.json
    ├── vite.config.js               # 开发代理：/api → http://localhost:8080
    └── src/
        ├── api/                     # http.js 拦截器 + index.js 六组接口
        ├── components/              # BaseChart、三个表单/抽屉组件
        ├── layouts/                 # AppLayout（侧栏 + 顶栏）
        ├── router/                  # 路由表 + 登录守卫
        ├── stores/                  # Pinia：token 与当前用户
        ├── styles/main.css          # 全局样式
        ├── utils/format.js          # 状态字典、时间格式化
        └── views/                   # 12 个页面
```

---

## 三、环境要求（本机实测）

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17+ | 开发环境使用 17.0.21.1 |
| Maven | 3.9+ | 开发环境使用 3.9.16 |
| MySQL | 8.0+ | 开发环境使用 8.0.31，默认端口 3306 |
| Node.js | 18+ | 开发环境使用 24.14.0，`npm` 随 Node 一起安装 |
| 控制台编码 | GBK ⚠️ | 控制台日志中文可能乱码，接口返回正常，见常见问题 |

> 如果命令行直接敲 `mvn` 提示"无法识别"，说明 PATH 里还是旧的 Maven 路径，
> 确认使用的是 Maven 3.9+，并把它的 `bin` 目录加入 `PATH`，或按常见问题第 1 条修环境变量。

---

## 四、快速开始（六步）

### 第 1 步：导入数据库 ✅ 已完成

在 **cmd**（不是 PowerShell）里执行，`<` 重定向会把文件原始字节直接交给 mysql，不会经过任何编码转换：

```bat
cd team-project-management\database
mysql -uroot -p --default-character-set=utf8mb4 < init.sql
```

脚本会建库 `tpm`、建 11 张表、插入 2 个系统角色与 2 个测试账号，全部用 `ON DUPLICATE KEY UPDATE`，**可以重复执行**。

导入完立刻用这 4 句确认（有任何一句返回 0 行，说明没导进去，看第九节常见问题）：

```sql
USE tpm;
SELECT COUNT(*) FROM sys_user;    -- 期望 2
SELECT COUNT(*) FROM sys_role;    -- 期望 2
SELECT COUNT(*) FROM sys_config;  -- 期望 3
SHOW TABLES;                      -- 期望 11 张
```

实测结果：`tpm` 库 11 张表；`sys_role` 2 条（ADMIN / USER）；`sys_user` 2 条（admin / zhangsan），中文无乱码；`sys_config` 3 条初始配置。

> 用 Navicat / Workbench / DataGrip 导入也可以，但有三个坑：文件必须按 **UTF-8** 打开、
> 连接的字符集必须是 utf8mb4、Workbench 还要在 Preferences → SQL Editor 里**关闭 Safe Updates**。
> 脚本已经针对 Safe Updates 改写（不再用多表 DELETE），但编码问题得在客户端这边解决。

### 第 2 步：确认数据库密码 ✅ 已完成

`src/main/resources/application.yml` 里的 `spring.datasource` 部分：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/tpm?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: "${TPM_DB_USERNAME:root}"
    password: "${TPM_DB_PASSWORD:root}"
```

本地开发默认使用 `root`（仅用于演示环境）。也可以通过环境变量
`TPM_DB_USERNAME`、`TPM_DB_PASSWORD` 覆盖数据库账号，不需要修改源码配置。
**提交论文/截图前不要把真实密码写进文档。**

### 第 3 步：编译打包 ✅ 已完成

```powershell
cd team-project-management
mvn -B -DskipTests clean package
```

实测输出：`BUILD SUCCESS`，生成 `target\tpm.jar`（约 32 MB，可执行 fat jar）。

### 第 4 步：启动服务 ✅ 已完成

```powershell
java -jar target\tpm.jar
```

或：

```powershell
mvn spring-boot:run
```

实测日志：`Tomcat started on port 8080 (http)`、`Started TpmApplication in 7.987 seconds`、`HikariPool-1 - Start completed.`

### 第 5 步：验收 ✅ 全部通过

```powershell
curl http://localhost:8080/api/health/ping
```

详见第八节测试结果。

### 第 6 步：启动前端 ✅ 已完成（需自行 `npm install`）

```powershell
cd tpm-web
npm install          # 首次只需一次
npm run dev          # 打开 http://127.0.0.1:5173
```

- 后端必须先启动（前端通过 Vite 代理把 `/api` 转发到 8080，无需改 CORS）。
- 登录账号 `admin / 123456`。
- 前端生产构建：`npm run build`，产物在 `tpm-web\dist`（实测 323 个模块、10.27 秒内完成）。

---

## 五、数据库设计（11 张表）

| 表名 | 说明 | 所属模块 |
| --- | --- | --- |
| sys_user | 用户 | 模块一/二 |
| sys_role | 系统角色（ADMIN / USER，仅两类） | 模块一/二 |
| sys_user_role | 用户-角色关联 | 模块一/二 |
| team | 团队（含 8 位邀请码） | 模块三 |
| team_member | 团队成员（OWNER / MEMBER） | 模块三 |
| project | 项目（PLANNING / IN_PROGRESS / FINISHED / ARCHIVED） | 模块四 |
| project_member | 项目成员（MANAGER / MEMBER） | 模块四 |
| task | 任务（TODO / DOING / DONE，HIGH / MEDIUM / LOW） | 模块五 |
| task_history | 任务操作历史（CREATE/UPDATE/STATUS/ASSIGN/COMMENT） | 模块五 |
| task_comment | 任务评论 | 模块五 |
| sys_config | 系统配置（预警阈值、默认分页、系统公告） | 模块八 |

设计要点：

- **逻辑删除**：业务表都有 `deleted`，MyBatis-Plus 自动过滤。
- **成员表例外**：`team_member` / `project_member` 用物理删除。因为唯一索引 `(team_id,user_id)` 与逻辑删除冲突，被移除的人将永远无法重新加入。
- **级联**：删除项目时在事务内依次清理任务评论、任务历史、任务、项目成员和项目；解散团队时还会清理团队下全部项目的同类子记录，再删除团队与团队成员。任务是逻辑删除，评论按实体规则逻辑删除，任务历史与成员关联为物理清理；事务保证中途失败不会留下半套数据。
- **索引**：`task` 上有 `(status, due_date)` 复合索引，专门服务预警查询。

---

## 六、接口总览（58 个）

所有接口统一返回：

```json
{ "code": 200, "message": "操作成功", "data": {} }
```

`code` 与 HTTP 状态码的约定：业务错误一律 HTTP 200 + 业务 code（400/401/403/404/500），
鉴权失败由 Spring Security 直接返回 HTTP 401/403（响应体同样是上面的结构）。

### 6.1 基础（模块一）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/health/ping | 服务存活检查 |
| GET | /api/health/db | 数据库连通检查 |
| GET | /api/demo/success | 正常响应示例 |
| GET | /api/demo/business-error | 业务异常示例 |
| GET | /api/demo/unauthorized | 未登录示例 |
| GET | /api/demo/param?name= | 参数校验示例 |
| GET | /api/demo/system-error | 系统异常示例 |

### 6.2 认证（模块二）

| 方法 | 路径 | 说明 | 权限 |
| --- | --- | --- | --- |
| POST | /api/auth/register | 注册（默认 USER 角色） | 公开 |
| POST | /api/auth/login | 登录，返回 JWT | 公开 |
| GET | /api/auth/me | 当前用户信息 | 登录 |
| POST | /api/auth/logout | 退出（前端删 token 即可） | 登录 |
| PUT | /api/auth/password | 修改密码 | 登录 |
| GET | /api/demo/admin-only | 仅管理员可访问 | ADMIN |

### 6.3 团队（模块三）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/teams | 创建团队 |
| GET | /api/teams | 我加入的团队 |
| POST | /api/teams/join | 凭邀请码加入 |
| GET | /api/teams/{teamId} | 团队详情 |
| PUT | /api/teams/{teamId} | 修改团队（负责人） |
| DELETE | /api/teams/{teamId} | 解散团队（负责人，级联） |
| GET | /api/teams/{teamId}/members | 成员列表 |
| DELETE | /api/teams/{teamId}/members/{userId} | 移除成员（负责人） |
| POST | /api/teams/{teamId}/transfer-owner?userId= | 转让负责人 |

### 6.4 项目（模块四）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/projects | 创建项目 |
| GET | /api/projects?teamId= | 我参与的项目 |
| GET | /api/projects/{projectId} | 项目详情 |
| PUT | /api/projects/{projectId} | 修改项目 |
| DELETE | /api/projects/{projectId} | 删除项目（级联任务） |
| PUT | /api/projects/{projectId}/status?status= | 修改状态 |
| GET | /api/projects/{projectId}/members | 项目成员 |
| POST | /api/projects/{projectId}/members | 添加成员 |
| DELETE | /api/projects/{projectId}/members/{userId} | 移除成员 |

### 6.5 任务（模块五）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/tasks | 创建任务 |
| GET | /api/tasks?projectId=&status=&assigneeId= | 项目任务列表 |
| GET | /api/tasks/my?status= | 我负责的任务 |
| GET | /api/tasks/board?projectId= | 看板（三列） |
| GET | /api/tasks/{taskId} | 任务详情 |
| PUT | /api/tasks/{taskId} | 修改任务 |
| PUT | /api/tasks/{taskId}/status?status= | 改状态 |
| PUT | /api/tasks/{taskId}/assignee?assigneeId= | 换负责人 |
| DELETE | /api/tasks/{taskId} | 删除任务 |
| GET | /api/tasks/{taskId}/history | 操作历史 |
| GET | /api/tasks/{taskId}/comments | 评论列表 |
| POST | /api/tasks/{taskId}/comments | 发表评论 |
| DELETE | /api/tasks/{taskId}/comments/{commentId} | 删除评论 |

### 6.6 统计与预警（模块六）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/stats/project/{projectId} | 项目统计 |
| GET | /api/stats/project/{projectId}/members | 成员负载 |
| GET | /api/stats/team/{teamId} | 团队统计 |
| GET | /api/warnings/project/{projectId} | 项目预警 |
| GET | /api/warnings/team/{teamId} | 团队预警 |
| GET | /api/warnings/my | 我的预警 |

### 6.7 系统管理（模块八，仅 ADMIN）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/admin/users | 账号分页（keyword / status / page / size） |
| PUT | /api/admin/users/{userId}/status | 启用（1）/ 停用（0） |
| PUT | /api/admin/users/{userId}/reset-password | 重置为默认密码 123456 |
| GET | /api/admin/roles | 系统角色列表（含账号数） |
| PUT | /api/admin/users/{userId}/role?roleCode= | 设置系统角色（ADMIN / USER） |
| GET | /api/admin/system/status | 运行状态（JVM、数据库、数据量、近 7 日新增） |
| GET | /api/admin/config | 系统配置列表 |
| PUT | /api/admin/config | 修改配置（键值） |

> 管理员**不具备**任何团队、项目、任务的数据权限。数据的可见范围由成员关系决定，
> `/api/admin/**` 只处理账号本身，这一取舍的理由见 `docs/模块八-系统管理员.md` 第一节。

**管理员登录后看到的是一个"系统维护台"，不是一个业务系统：**

- 登录成功直接落地 `/admin/users`，不会先进工作台；
- 侧边栏只保留「系统管理」（账号管理 / 系统配置与监控）和「个人中心」，团队、项目、我的任务、预警中心全部不渲染；
- 顶栏的预警铃铛也隐藏（预警是业务数据，管理员不该看到）；
- 手动输入 `/teams`、`/projects` 这类地址，路由守卫会把他送回 `/admin/users`；
- 个人中心的"协作概览"对管理员不显示，也不发那三个必然 403 的请求。

---

## 七、前端页面（12 个）

| 路由 | 页面 | 主要功能 |
| --- | --- | --- |
| `/login` | 登录 | 登录后跳回原页面 |
| `/register` | 注册 | 用户名/密码规则前端同步校验 |
| `/` | 工作台 | 我的待办、逾期与临期提醒、参与项目、完成趋势 |
| `/teams` | 团队 | 团队卡片、创建团队、凭邀请码加入 |
| `/teams/:id` | 团队详情 | 邀请码复制、成员管理、转让负责人、解散、团队项目 |
| `/projects` | 项目 | 按团队/状态筛选、新建、状态流转、删除 |
| `/projects/:id` | 项目详情 | **看板 / 任务列表 / 成员 / 统计分析** 四个页签 |
| `/my-tasks` | 我的任务 | 按状态与逾期筛选，一键推进状态，查看详情后可编辑任务 |
| `/warnings` | 预警中心 | 我的预警 / 团队预警，逾期行标红，点任务进详情后可编辑任务 |
| `/profile` | 个人中心 | 资料、修改密码、协作数据概览 |
| `/admin/users` | 账号管理（仅 ADMIN） | 搜索筛选、分页、启停、重置密码、授予/收回管理员 |
| `/admin/system` | 系统配置与监控（仅 ADMIN） | 运行时长、数据库、堆内存、数据总量、配置在线修改 |

几个前端设计要点：

- **请求统一封装**：`api/http.js` 负责注入 `Authorization: Bearer`、把 `{code,message,data}` 拆包、401 自动跳登录；页面只写 `const list = await teamApi.list()`。
- **角色决定按钮，后端决定权限**：页面按 `myRole` 隐藏"编辑/删除/添加成员"，但真正的校验全在后端（模块三～六的 403）。
- **管理员页双层拦截**：路由 `meta.adminOnly` + 侧边栏 `v-if="auth.isAdmin"` + 后端 `/api/admin/**` 的 `hasRole` 与方法级 `@PreAuthorize`，前端隐藏只是体验，不是安全边界。
- **状态字典集中**：`utils/format.js` 一张表描述状态的中文名、标签色、图表色，改一处全站生效。
- **图表复用**：`BaseChart.vue` 封装 ECharts 初始化与 `ResizeObserver` 自适应，避免每个页面写一遍。
- **看板三列 + 一键推进**：卡片上直接调 `PUT /api/tasks/{id}/status`、`/assignee`，不用进详情，演示时最直观。
- **预警铃铛实时刷新**：顶栏数字由 `stores/warnings.js` 统一维护；任务新增/修改/删除/状态或负责人变化、移出成员、删除项目/团队、调整预警阈值后立即重拉，路由切换与回到页面时刷新，页面可见期间每 30 秒自动刷新一次。管理员隐藏铃铛并不发预警请求。
- **任务编辑入口统一**：项目详情、我的任务、预警中心共用 `TaskFormDialog`；项目负责人、任务创建者、任务负责人可编辑，我的任务与预警中心缺少项目成员列表时会自动加载，换负责人仅项目负责人或任务创建者可选。

详见 `docs/模块七-前端实现.md`。

---

## 八、测试结果

### 8.1 模块一（8 条，全部通过）

`/api/health/ping` 返回 `{"code":200,"message":"后端服务运行正常","data":{"status":"UP",...}}`；
`/api/health/db` 返回 `{"database":"tpm","version":"8.0.31","connected":true}`；
其余异常路径分别返回 400/401/404/500 对应的业务码。

### 8.2 模块二（15 条，全部通过）

管理员登录返回 ADMIN 角色；`/api/auth/me` 正常；无令牌 401；密码错误 401；
注册新用户默认 USER；`/api/demo/admin-only` 对成员 403、对匿名 401；
改密后旧密码失效；用户名格式、空请求体均 400。

### 8.3 模块三（16 条，全部通过）

创建团队生成邀请码；重复加入 400；非成员 403；成员改团队信息 403；
移除后可重新加入（验证物理删除）；转让负责人三处同改；负责人退出 400；解散后列表为空。

### 8.4 模块四（20 条，全部通过）

非团队成员建项目 403；成员改项目 403；结束日期早于开始 400；非法状态 400；
添加非团队成员 400；移除负责人 400；删除后详情 404 且任务一并消失。

### 8.5 模块五（24 条，全部通过）

2 小时后截止 → `dueSoon:true`；已过期 → `overdue:true`；无截止 → 两者 false；
看板返回 `{"TODO":[...],"DOING":[],"DONE":[]}`；DONE 写 `completeTime`，重新打开后清空；
分派非成员 400；非创建者改任务 403；评论进历史。

### 8.6 模块六（9 条断言 + 6 接口，全部通过）

5 条任务造数（逾期/临期/正常/已完成/无截止）后：`taskTotal=5`、`todo=3`、`doing=1`、`done=1`、
`overdue=1`、`dueSoon=1`、`completionRate=20.00`、`memberCount=2`、`daysLeft=22`；
三类预警接口均返回 2 条（OVERDUE + DUE_SOON）；匿名 401、非成员 403、不存在项目 404；
解散团队后预警从 2 条变 0 条。

### 8.7 前端（构建通过）

模块七交付时：`npm run build` → `323 modules transformed`、`built in 10.27s`，10 个页面按路由分包（`ProjectDetailView` 92 KB、`DashboardView` 20 KB、`WarningsView` 24 KB 等），无编译错误、无未解析导入。

模块八新增账号管理页后再次构建通过：`✓ 2272 modules transformed`、`✓ built in 11.03s`，产物中新增 `AdminUsersView`（13.34 kB）。

系统监控页 `AdminSystemView.vue` 与账号页的角色操作是在受限沙箱内改的，完整 `vite build` 未能复跑，
改用 `@vue/compiler-sfc` 对全部 SFC 逐个做 `parse + compileScript + compileTemplate` 校验：**18/18 通过**（含新增页）。
你在本机执行 `npm run build` 即可复核。

另用脚本比对了前端全部 `xxxApi.yyy()` 调用与 `api/index.js` 里定义的方法，结果 `ALL_API_CALLS_OK`。

> 说明：本次构建在受限沙箱内用 pnpm 安装依赖并临时规避了 esbuild 子进程限制，`node_modules` 已清理。
> 你在自己机器上只需 `cd tpm-web && npm install && npm run dev`，走的是标准流程。

复核整改后再次复验：个人中心状态占比修正后，18 个 SFC 的 `parse + compileScript + compileTemplate` 全部通过；在同一受限环境临时规避 esbuild 服务限制后完成完整打包，`2274 modules transformed`、`built in 10.50s`，`ProfileView` 正常产出。该次打包是验证用途的非压缩构建，正式交付仍建议在本机执行标准 `npm run build`。

2026-12-26 预警铃铛与任务编辑修复后：6 个改动的 SFC 用 `@vue/compiler-sfc` 逐个 `parse + compileScript + compileTemplate` 全部通过，新增 JS 模块 `node --check` 通过；随后在同一受限环境完成非压缩全量构建：`2276 modules transformed`、`built in 9.12s`，全部页面与组件 chunk 正常产出。

### 8.8 模块八·账号维护（29 条断言，全部通过）

| 分组 | 实测结果 |
| --- | --- |
| 鉴权 | 匿名 401、成员 403、管理员 200 |
| 查询 | 分页与 `pages` 正确、每条记录带角色数组、按用户名与中文姓名搜索命中、`size=1000` 被夹到 100 |
| 状态 | `status=5` → 400「状态只能是 0（停用）或 1（启用）」；停用自己 → 400「不能停用自己的账号」；停用后登录 → **403「账号已被停用，请联系管理员」**；按 `status=0` 能筛出；重新启用后可登录 |
| 重置 | 返回 `data:"123456"`，用新密码登录成功；不存在的用户 404 |
| 令牌 | 停用后**用未过期的旧令牌**发请求 → 401（停用即时生效，不等令牌过期） |

### 8.9 模块八·角色管理与系统配置（26 条断言，全部通过）

| 分组 | 实测结果 |
| --- | --- |
| 角色模型 | `/api/admin/roles` 只返回 ADMIN 与 USER 两类；旧角色 PROJECT_MANAGER / MEMBER 迁移后已删除；zhangsan 自动落到 USER |
| 配置读写 | 阈值 24 → 48 保存后回读为 48，再恢复 24；`0` 被拒「临期预警阈值需为 1～720 之间的整数（小时）」；未知键 404「配置项不存在」 |
| 授予/收回 | admin 授予 zhangsan ADMIN，**旧令牌立刻**可访问管理端（每次请求从库读角色，不等令牌过期）；收回后同一令牌立刻 403 |
| 自我保护 | 管理员改自己的角色 → 403「不能修改自己的系统角色，请由其他管理员操作」；非法角色编码 400；不存在用户 404 |
| 双管理员 | 两个管理员时 B 可把 A 降为 USER（A 令牌立即 403）；重复设置同一角色幂等；结束后恢复 admin=ADMIN、zhangsan=USER |
| 运行状态 | `/api/admin/system/status` 返回运行时长、Java/OS、堆内存、MySQL 8.0.31、6 类数据量与近 7 日新增 |
| 鉴权 | 匿名 401、普通用户 403、管理员 200 |

### 8.10 自动化回归

`mvn test` 共 9 个测试全部通过（0 失败、0 跳过）。除 Spring 上下文加载外，包含 8 个权限与数据一致性回归用例：

- 被移出项目的用户即使仍是任务创建者，也不能继续推进任务；
- 项目/任务 PUT 更新可以真正清空描述、日期和截止时间；
- 团队负责人可以按统一规则访问团队内项目；
- 移除团队成员时会同步删除项目成员关系、取消未完成任务分派并写入历史。
- 删除带评论与历史的任务所属项目时，先清任务评论、任务历史，再清任务、项目和项目成员，且处于同一事务；
- 解散含任务数据的团队时，级联清理每个项目的评论、历史、任务、项目成员与项目，再清理团队和团队成员。
- 任务负责人可编辑自己负责任务的标题、描述、优先级、截止时间，但不能把任务改派给他人或删除他人创建的任务（返回 403）。
- 既非项目负责人、也非任务创建人或任务负责人的普通项目成员，修改该任务仍返回 403。

另在隔离数据库（MySQL 3307）与隔离服务（18080）上复跑 5 组业务验证：基础/RBAC 57 条、阈值异常回退 9 条、成员权限边界 51 条、项目删除 34 条、团队解散 45 条，共 **196 条断言全部通过**。其中验证了管理员把阈值由 24 改为 48 后，任务卡、看板、详情与项目/团队/个人预警统一按 48 小时判定；数据库阈值模拟为非法值 `0` 时统一回退到 `24`，恢复正常值后回到 24。

---

## 九、常见问题

| 现象 | 原因 | 解决 |
| --- | --- | --- |
| `mvn` 无法识别 | Maven 没有安装，或 `bin` 目录不在 PATH 中 | 安装 Maven 3.9+，把 `bin` 目录加入 PATH，并重新打开终端 |
| 控制台中文乱码 | 平台编码 GBK | `chcp 65001`，或 IDEA 里设 `-Dfile.encoding=UTF-8`；不影响接口 |
| `No MyBatis mapper was found` | 启动时扫描不到 Mapper 包 | 正常现象，有 Mapper 后自动消失 |
| 启动报 `Unable to rename tpm.jar` | 旧进程占用 jar | `netstat -ano \| findstr :8080` 找 PID，`taskkill /PID xxx /F` |
| 启动报 `Unable to create tempDir` | 系统临时目录权限/被清理 | 加参数 `-Djava.io.tmpdir=<可写临时目录>` 后重启 |
| 所有接口 401 | 没带令牌，或 `Bearer` 后缺空格，或令牌过期（120 分钟） | 重新登录 |
| 登录成功但仍 403 | 访问了 ADMIN 接口 | 用 admin 账号 |
| 登录 401 但密码没错 | 数据库中存的是明文或旧哈希 | 重新执行 init.sql 覆盖为 BCrypt |
| 注册提示"用户名已被占用" | 用户名唯一 | 换用户名 |
| 统计和列表对不上 | 有孤儿数据（历史遗留） | 重新执行 init.sql；新版本已加级联 |
| 截止时间差 8 小时 | 前端传了带 `Z` 的 UTC 时间 | 传 `yyyy-MM-dd HH:mm:ss`（本地时间） |
| 前端 `npm install` 卡住 | 默认源慢 | `npm config set registry https://registry.npmmirror.com` |
| 前端页面能开但接口 401/404 | 后端没启动，代理转发到空端口 | 先确认 `http://localhost:8080/api/health/ping` 通 |
| 前端刷新页面 404 | history 模式需要服务端回退 | 开发环境正常；Nginx 加 `try_files $uri $uri/ /index.html` |
| 图表不显示 | 隐藏页签内容器宽高为 0 | 页签加 `lazy`，或给容器固定高度 |
| 登录后侧边栏没有"系统管理" | 当前账号不是 ADMIN | 用 admin 登录，或在账号管理页给自己授予管理员 |
| 改了预警阈值但预警条数没变 | 阈值存在 `sys_config`，每次请求实时读取 | 确认保存成功；铃铛会在保存后立即刷新，若仍不变就检查任务截止时间是否落在新阈值内 |
| `sys_role` 里还残留 MEMBER / PROJECT_MANAGER | 数据库是旧脚本建的 | 重新执行 `init.sql`，第 5.1 节会自动迁移并删除旧角色 |
| 导入后表是空的 / 查询返回 0 行 | 客户端按 GBK 打开了 UTF-8 文件，中文 INSERT 报 1366 后中止；或工具只执行了前几条 | 用 cmd 的 `<` 重定向导入；GUI 里把文件编码设为 UTF-8、连接字符集设为 utf8mb4 |
| 导入报 `ERROR 1175 ... safe update mode` | 客户端开了安全更新（Workbench 默认开） | 新脚本已改写绕过；若仍报，Edit → Preferences → SQL Editor 取消 Safe Updates |
| 导入报 `ERROR 1366 Incorrect string value` | 同上，编码不对 | 确认 `--default-character-set=utf8mb4`，文件按 UTF-8 保存/打开 |
| 导入报 `ERROR 1045 Access denied` | 密码错或 root 无权限 | 换成有建库权限的账号，或先用 `mysql -uroot -p` 手动登录验证密码 |

---

## 十、配置项

`application.yml` 中与业务相关的自定义配置：

```yaml
tpm:
  warning-threshold-hours: 24        # 仅作兜底默认值，正常以数据库 sys_config 为准
  jwt:
    secret: "${TPM_JWT_SECRET:tpm-graduation-project-jwt-secret-key-2026-change-me}"
    expire-minutes: 120              # 令牌有效期（分钟）
    header: Authorization
    prefix: "Bearer "
```

- **业务配置存在数据库里**：临期预警阈值、任务默认分页大小、系统公告都在 `sys_config` 表，
  管理员登录后在 `/admin/system` 页面直接改，保存即生效（每次请求实时读取），不用改代码也不用重启。
- `tpm.warning-threshold-hours` 只在数据库里查不到该配置时兜底。
- `jwt.secret` 至少 32 字节；当前 50 字节，JJWT 会自动选 HS384（比 HS256 更强）。
- 部署时通过 `TPM_JWT_SECRET` 注入随机密钥，通过 `TPM_DB_PASSWORD` 注入数据库密码。
- **提交前务必不要使用示例 secret 和真实数据库密码**。

---

## 十一、与论文的对应关系

| 论文位置 | 可用的素材 |
| --- | --- |
| 第四章 系统设计 | `docs/` 模块二～六的表结构、状态机、权限矩阵 |
| 第四章 4.10 预警设计 | 模块六文档第二节的两个判定口径与阈值设计 |
| 第五章 系统实现 | 各模块"接口说明"的实测请求/响应；`docs/模块七-前端实现.md` 的 12 个页面与截图建议 |
| 第五章 界面实现 | 第七节页面清单 + 每页一张截图（登录、工作台、看板、预警中心、账号管理） |
| 第五章 系统管理 | `docs/模块八-系统管理员.md`：管理员四块职责边界、双层权限、角色授予即时生效、配置热更新、运行状态监控 |
| 第六章 创新点 | 模块六文档第七节：预警四象限、任务事件分析；看板的逾期/临期标记 |
| 第六章 测试 | 第八节 58 个接口 + 12 个页面的测试结果 |
| 第七章 总结 | 各模块文档的"关键设计说明"与踩坑记录（如 MyBatis record 映射、`updateById` 忽略 null） |

---

## 十二、下一步

前后端均已交付，接下来是**出成果材料**：

1. 按 `docs/` 七份文档，把表结构、状态机、权限矩阵搬进论文第四、五章。
2. 启动前后端，逐页截图（登录、工作台、团队详情、项目看板、预警中心、统计分析、账号管理）。
3. 按第八节的用例表整理第六章的测试表。
4. 演示前一晚：改数据库密码、改 `jwt.secret`、把演示账号密码改成自己的。
5. 演示「系统管理员」按四块走一遍：账号管理（停用 zhangsan → 他登录提示"账号已被停用" → 启用恢复）、角色管理（把 zhangsan 设为管理员 → 他刷新页面即出现管理菜单 → 收回）、系统配置（把阈值 24 改 48 并说明立即生效）、系统监控（运行时长、数据量、近 7 日新增）。

可选增强（不影响毕业）：

- 项目/团队的"导出 Excel"；
- 任务附件上传；
- 看板拖拽（当前是一键推进按钮，效果等价且更稳）；
- 定时任务每天 9:00 推送临期提醒邮件。

---

## 十三、备注

- 初始账号：`admin / 123456`（ADMIN）、`zhangsan / 123456`（USER）。**演示前改成自己的密码。**
- 管理员重置密码固定为 `123456`（常量 `AdminUserServiceImpl.DEFAULT_PASSWORD`），改它会同时影响 `init.sql` 里的初始密码，两处要一起改。
- 数据库脚本可重复执行，重建演示数据直接再跑一次 `init.sql` 即可（会覆盖密码与角色关联）。
- 本机若用 `-Dmaven.repo.local` 指定过仓库，命令行直接 `mvn` 也能用；工程内不包含任何本地仓库副本。
- 前端 `node_modules` 未随工程交付（体积大且与本机无关），首次运行请执行 `npm install`。
---

## 十四、设计说明（原代码注释整理）

代码里只保留必要的结构，设计上的取舍统一记在这里，写论文或答辩被问到时按条目查。

### 14.1 统一响应

所有接口返回 `{code, message, data}`。业务失败用 `code` 表达（400 参数、401 未登录、403 无权限、404 不存在、500 服务器错误），HTTP 状态码基本保持 200，只有 Spring Security 拦下的未认证/无权限才返回真实的 401/403。
这样做的好处是前端只需判断 `code`，不用为每个接口写一套 HTTP 分支；代价是纯 REST 视角下不够"标准"，属于工程取舍。

### 14.2 认证与密码

- 登录成功后签发 JWT，载荷里带 `uid` 与 `roles`，有效期 2 小时；服务端不存 session，横向扩展不需要共享会话。
- 密码用 BCrypt 存哈希，同一明文每次盐不同，所以两条哈希不一样是正常的。
- 每次请求由过滤器解析 token 并回查数据库中的用户状态 —— 停用账号、改角色都是"下次请求立即生效"，不需要等 token 过期。
- 用户名 4～20 位字母数字下划线、密码 6～20 位，前后端同一套规则。

### 14.3 两种"角色"不是一回事

- **系统角色**（`sys_role`）只有 `ADMIN` / `USER`，回答的是"能不能进系统管理后台"。
- **业务身份**（`team_member.member_role` 的 `OWNER`/`MEMBER`、`project_member.member_role` 的 `MANAGER`/`MEMBER`）回答的是"在这个团队/项目里能做什么"。

把 `PROJECT_MANAGER`、`MEMBER` 塞进 `sys_role` 是早期版本的错误做法，`init.sql` 第 5.1 节会把旧数据迁移到 `USER` 并删掉这两个角色。

### 14.4 权限的三道关

1. 前端：菜单按角色渲染、按钮按 `myRole` 隐藏 —— 只是体验，不是安全边界；
2. 接口：`/api/admin/**` 走 `hasRole('ADMIN')`，其余业务接口要求登录；
3. 服务层：团队成员 / 项目成员校验，不满足直接 403，团队负责人、项目负责人的专属操作再单独判断。

所以"管理员看不到别人的项目"不是靠前端藏，而是后端根本不给数据。

### 14.5 管理员边界

管理员负责账号、角色、系统配置、运行状态四件事，**不参与任何团队、项目、任务的业务数据**。
界面上表现为两套互斥的导航：管理员登录落地 `/admin/users`，侧边栏只有账号管理与系统配置，手动输入业务地址会被守卫送回。

### 14.6 成员表为什么不做逻辑删除

`team_member`、`project_member` 上有 `(team_id, user_id)` 唯一索引。如果做成 `deleted` 逻辑删除，被移除的人再次加入时会撞唯一键，等于"永久拉黑"。所以退出即物理删除，唯一索引才能表达"当前成员"。

### 14.7 团队与项目的级联

解散团队、删除项目时会连带清理成员、任务、评论与历史，避免留下指向不存在对象的孤儿数据；这一步在服务层用事务完成。

### 14.8 任务状态与进度预警

- 状态机：`TODO`（待处理）→ `DOING`（进行中）→ `DONE`（已完成），允许回退。
- 每次状态、负责人、截止时间变化都写一条 `task_history`，看板之外还能回答"这个任务为什么延期"。
- 预警规则：未完成且 `due_time` 已过为"已逾期"；距离截止不足阈值（默认 24 小时，存 `sys_config.warning.threshold.hours`）为"即将到期"。阈值改完立即生效，因为每次读库、不做缓存。

### 14.9 统计口径

项目统计按项目内任务聚合：总数、完成数、逾期数、完成率、状态分布、成员负载；团队与个人统计同理。
口径统一在 `StatsService`，前端只做展示，避免同一指标在两处算出两个数。

### 14.10 前端约定

- `api/http.js` 统一注入 `Authorization`、拆 `{code,message,data}`、401 自动跳登录，页面只写 `const list = await teamApi.list()`。
- 状态字典集中在 `utils/format.js`，中文名、标签色、图表色一处改全站生效。
- `BaseChart.vue` 封装 ECharts 与 `ResizeObserver`，页面只传配置。

## 十五、复核与优化建议

- 复核日期：2026-12-22。原始发现、处理方向与整改证据详见 [毕业设计项目复核与优化建议](docs/毕业设计项目复核与优化建议.md) 文末“六、整改记录”。
- 原始复核通过后端编译、5 条自动化测试与数据库可读性；当时前端受沙箱限制仅完成静态语法校验。复核后已追加 2 条级联回归测试并更新为 **7 条 Maven 测试全通过**，在隔离环境完成 **196 条业务断言**；前端再次通过 18 个 SFC 编译及非压缩打包（2274 模块，10.50 秒）。未据此声称已在浏览器逐页点验。
- 已整改：个人任务状态与逾期交叉计数、统一预警阈值来源、项目删除/团队解散子表清理、统计与预警 SQL 的逻辑删除过滤复核，以及管理员权限边界回归。详细范围和边界见文末整改记录。
