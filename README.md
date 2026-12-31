# 团队项目管理系统

基于 Spring Boot 3 和 Vue 3 的前后端分离项目管理系统，是毕业设计《基于 Spring Boot + Vue 的团队项目管理系统设计与实现》的配套实现。系统面向学生小组和小型团队，围绕「团队 → 项目 → 任务 → 进度」组织协作，支持本地运行。

## 主要功能

- **账号与认证**：注册、登录、JWT 鉴权、密码修改、账号启停。
- **团队管理**：创建团队、邀请码加入、成员管理、负责人转让、解散团队。
- **项目管理**：项目创建与维护、项目成员管理、项目状态流转。
- **任务协作**：任务创建与编辑、三态看板、负责人分派、评论与操作历史。
- **统计与预警**：项目与成员统计、逾期和临期预警、顶栏预警铃铛自动刷新。
- **系统维护（扩展）**：管理员维护账号、系统角色和运行期配置，查看服务状态；不参与团队业务数据。

任务负责人可以在「我的任务」「预警中心」和项目详情中编辑自己的任务并推进状态。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.3、Spring Security、JWT、MyBatis-Plus、MySQL 8、Maven |
| 前端 | Vue 3、Vite 6、Vue Router、Pinia、Element Plus、ECharts、Axios |

## 目录结构

```text
.
├── team-project-management/   # Spring Boot 后端、数据库脚本
│   ├── database/init.sql      # 建库、建表及初始化数据
│   ├── src/
│   └── README.md              # 完整项目说明
└── tpm-web/                    # Vue 3 前端
    ├── src/
    ├── package.json
    └── vite.config.js
```

## 本地运行

环境要求：JDK 17+、Maven 3.9+、MySQL 8+、Node.js 18+。

1. 导入数据库脚本（Windows 建议在 cmd 中执行）：

   ```bat
   mysql -uroot -p --default-character-set=utf8mb4 < team-project-management\database\init.sql
   ```

2. 启动后端（默认使用 `localhost:3306/tpm`，可通过 `TPM_DB_USERNAME`、`TPM_DB_PASSWORD` 覆盖数据库账号）：

   ```powershell
   cd team-project-management
   mvn -DskipTests package
   java -jar target/tpm.jar
   ```

3. 新开终端启动前端：

   ```powershell
   cd tpm-web
   npm install
   npm run dev
   ```

4. 浏览器访问 `http://127.0.0.1:5173`。初始账号为 `admin / 123456`（系统管理员）和 `zhangsan / 123456`（普通用户）；体验团队协作时可再注册一个普通账号。

> `application.yml` 中的数据库密码和 JWT 密钥只用于本地演示。部署前请通过 `TPM_DB_PASSWORD`、`TPM_JWT_SECRET` 等环境变量替换，并修改演示账号密码。

## 文档

功能说明、角色权限、业务规则、数据库设计、接口清单、前端页面、验证记录和常见问题统一见 [项目说明](team-project-management/README.md)。
