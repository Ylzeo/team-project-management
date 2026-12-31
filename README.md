# 团队项目管理系统

基于 Spring Boot 3 + Vue 3 的团队项目管理系统，作为毕业设计《基于 Spring Boot + Vue 的团队项目管理系统设计与实现》的配套实现。系统围绕团队协作中的“人、项目、任务、进度”提供完整闭环，前后端分离，可本地运行。

## 主要功能

- **用户与权限**：注册、登录、JWT 鉴权、角色权限控制。
- **团队管理**：创建团队、邀请码加入、成员管理、负责人转让、解散团队。
- **项目管理**：项目新建与维护、项目成员管理、项目状态流转。
- **任务协作**：任务新建与编辑、三态看板、任务负责人分派、评论与操作历史。
- **统计与预警**：项目与成员统计、已完成/逾期/临期预警、顶栏预警铃铛自动刷新。
- **系统管理**：管理员维护账号、角色与系统配置，查看服务运行状态。

## 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端 | Java 17、Spring Boot 3.3、Spring Security、JWT、MyBatis-Plus、MySQL 8、Maven |
| 前端 | Vue 3、Vite 6、Vue Router、Pinia、Element Plus、ECharts、Axios |

## 目录结构

```text
.
├── team-project-management/   # Spring Boot 后端、数据库脚本与设计文档
│   ├── database/init.sql      # 建库、建表及初始化数据
│   ├── docs/                  # 各模块设计与实现说明
│   ├── src/
│   └── README.md              # 完整使用说明、接口清单与测试记录
└── tpm-web/                   # Vue 3 前端
    ├── src/
    ├── package.json
    └── vite.config.js
```

## 本地运行

环境要求：JDK 17+、Maven 3.9+、MySQL 8+、Node.js 18+。

1. 在 MySQL 中导入数据库脚本（Windows 建议在 cmd 中执行）：

   ```bat
   mysql -uroot -p --default-character-set=utf8mb4 < team-project-management\database\init.sql
   ```

2. 启动后端（默认连接 `localhost:3306/tpm`，账号密码可用环境变量 `TPM_DB_USERNAME`、`TPM_DB_PASSWORD` 覆盖）：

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

4. 浏览器访问 `http://127.0.0.1:5173`。初始化演示账号为 `admin / 123456`（管理员）和 `zhangsan / 123456`（普通用户）。

> `application.yml` 中的数据库密码、JWT 密钥都有本地演示用默认值，部署前请通过 `TPM_DB_PASSWORD`、`TPM_JWT_SECRET` 等环境变量替换，并修改演示账号密码。
> 更完整的配置、接口、权限说明与测试记录见 [后端 README](team-project-management/README.md)。

## 文档

后端使用说明与测试结果：[team-project-management/README.md](team-project-management/README.md)

- [用户认证与权限管理](team-project-management/docs/模块二-用户认证与权限管理.md)
- [团队管理](team-project-management/docs/模块三-团队管理.md)
- [项目管理](team-project-management/docs/模块四-项目管理.md)
- [任务管理](team-project-management/docs/模块五-任务管理.md)
- [统计分析与进度预警](team-project-management/docs/模块六-统计分析与进度预警.md)
- [前端实现](team-project-management/docs/模块七-前端实现.md)
- [系统管理员](team-project-management/docs/模块八-系统管理员.md)

## 测试

后端使用 `mvn test` 运行 Spring 上下文与权限回归测试，共 9 个测试通过；前端已通过 Vite 完整构建校验。详细记录见后端 README 的“测试结果”章节。
