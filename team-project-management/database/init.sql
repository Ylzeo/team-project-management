CREATE DATABASE IF NOT EXISTS `tpm`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `tpm`;

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    VARCHAR(50)  NOT NULL                COMMENT '登录用户名，唯一',
    `password`    VARCHAR(100) NOT NULL                COMMENT '密码（BCrypt 哈希值，非明文）',
    `real_name`   VARCHAR(50)  DEFAULT NULL            COMMENT '真实姓名',
    `email`       VARCHAR(100) DEFAULT NULL            COMMENT '邮箱',
    `phone`       VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
    `status`      TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1 启用，0 停用',
    `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 未删除，1 已删除',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_username` (`username`),
    KEY `idx_sys_user_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '系统用户表';

CREATE TABLE IF NOT EXISTS `sys_role` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `role_name`   VARCHAR(50) NOT NULL                COMMENT '角色名称，如 系统管理员',
    `role_code`   VARCHAR(50) NOT NULL                COMMENT '角色编码，如 ADMIN、USER（系统级角色只有这两类）',
    `description` VARCHAR(200) DEFAULT NULL           COMMENT '角色说明',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_role_code` (`role_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '系统角色表';

CREATE TABLE IF NOT EXISTS `sys_user_role` (
    `id`      BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id` BIGINT NOT NULL                COMMENT '用户 ID',
    `role_id` BIGINT NOT NULL                COMMENT '角色 ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_role` (`user_id`, `role_id`),
    KEY `idx_sys_user_role_role` (`role_id`),
    CONSTRAINT `fk_sys_user_role_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_sys_user_role_role` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '用户角色关联表';

INSERT INTO `sys_role` (`role_name`, `role_code`, `description`) VALUES
    ('系统管理员', 'ADMIN', '维护用户账号、系统角色和基础配置，查看系统运行状态；不参与业务数据操作'),
    ('普通用户',   'USER',  '参与团队与项目协作的普通账号，业务身份由团队成员表和项目成员表决定')
ON DUPLICATE KEY UPDATE
    `role_name`   = VALUES(`role_name`),
    `description` = VALUES(`description`);

SET @old_member_role := (SELECT `id` FROM `sys_role` WHERE `role_code` = 'MEMBER' LIMIT 1);
SET @old_pm_role := (SELECT `id` FROM `sys_role` WHERE `role_code` = 'PROJECT_MANAGER' LIMIT 1);
SET @user_role := (SELECT `id` FROM `sys_role` WHERE `role_code` = 'USER' LIMIT 1);

INSERT IGNORE INTO `sys_user_role` (`user_id`, `role_id`)
SELECT ur.`user_id`, @user_role
FROM `sys_user_role` ur
WHERE ur.`role_id` IN (@old_member_role, @old_pm_role);

DELETE FROM `sys_user_role` WHERE `role_id` = @old_member_role;
DELETE FROM `sys_user_role` WHERE `role_id` = @old_pm_role;

DELETE FROM `sys_role` WHERE `role_code` IN ('MEMBER', 'PROJECT_MANAGER');

INSERT INTO `sys_user` (`username`, `password`, `real_name`, `email`, `status`) VALUES
    ('admin',    '$2a$10$9Ym267498fo61Arr0BnjmeA4xmmQ3wuL79U0cm6Fl6ub.GPAYprte', '系统管理员', 'admin@example.com',    1),
    ('zhangsan', '$2a$10$CrjUe8AO7KRUpnlMCtRj0.zEI0kGBWUQeNi7LKEojw8oJuwMU3raS', '张三',       'zhangsan@example.com', 1)
ON DUPLICATE KEY UPDATE
    `password`  = VALUES(`password`),
    `real_name` = VALUES(`real_name`),
    `email`     = VALUES(`email`),
    `status`    = VALUES(`status`);

INSERT INTO `sys_user_role` (`user_id`, `role_id`)
SELECT u.`id`, r.`id`
FROM `sys_user` u, `sys_role` r
WHERE (u.`username` = 'admin' AND r.`role_code` = 'ADMIN')
   OR (u.`username` = 'zhangsan' AND r.`role_code` = 'USER')
ON DUPLICATE KEY UPDATE `user_id` = VALUES(`user_id`);

CREATE TABLE IF NOT EXISTS `team`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '团队 ID',
    `team_name`   VARCHAR(100) NOT NULL                COMMENT '团队名称',
    `description` VARCHAR(500)          DEFAULT NULL   COMMENT '团队简介',
    `owner_id`    BIGINT       NOT NULL                COMMENT '负责人用户 ID',
    `invite_code` VARCHAR(16)  NOT NULL                COMMENT '邀请码，成员凭它加入',
    `status`      TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1 正常，0 已解散',
    `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 未删除，1 已删除',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_team_invite_code` (`invite_code`),
    KEY `idx_team_owner` (`owner_id`),
    CONSTRAINT `fk_team_owner` FOREIGN KEY (`owner_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '团队表';

CREATE TABLE IF NOT EXISTS `team_member`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `team_id`     BIGINT      NOT NULL                COMMENT '团队 ID',
    `user_id`     BIGINT      NOT NULL                COMMENT '用户 ID',
    `member_role` VARCHAR(20) NOT NULL DEFAULT 'MEMBER' COMMENT '团队内角色：OWNER 负责人，MEMBER 普通成员',
    `join_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_team_member` (`team_id`, `user_id`),
    KEY `idx_team_member_user` (`user_id`),
    CONSTRAINT `fk_team_member_team` FOREIGN KEY (`team_id`) REFERENCES `team` (`id`),
    CONSTRAINT `fk_team_member_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '团队成员表';

CREATE TABLE IF NOT EXISTS `project`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '项目 ID',
    `team_id`      BIGINT       NOT NULL                COMMENT '所属团队 ID',
    `project_name` VARCHAR(100) NOT NULL                COMMENT '项目名称',
    `description`  VARCHAR(1000)         DEFAULT NULL   COMMENT '项目简介',
    `status`       VARCHAR(20)  NOT NULL DEFAULT 'PLANNING' COMMENT '状态：PLANNING 规划中，IN_PROGRESS 进行中，FINISHED 已完成，ARCHIVED 已归档',
    `owner_id`     BIGINT       NOT NULL                COMMENT '项目负责人用户 ID',
    `start_date`   DATE                  DEFAULT NULL   COMMENT '计划开始日期',
    `end_date`     DATE                  DEFAULT NULL   COMMENT '计划结束日期',
    `deleted`      TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 未删除，1 已删除',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_project_team` (`team_id`),
    KEY `idx_project_owner` (`owner_id`),
    CONSTRAINT `fk_project_team` FOREIGN KEY (`team_id`) REFERENCES `team` (`id`),
    CONSTRAINT `fk_project_owner` FOREIGN KEY (`owner_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '项目表';

CREATE TABLE IF NOT EXISTS `project_member`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `project_id`  BIGINT      NOT NULL                COMMENT '项目 ID',
    `user_id`     BIGINT      NOT NULL                COMMENT '用户 ID',
    `member_role` VARCHAR(20) NOT NULL DEFAULT 'MEMBER' COMMENT '项目内角色：MANAGER 项目负责人，MEMBER 项目成员',
    `join_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_project_member` (`project_id`, `user_id`),
    KEY `idx_project_member_user` (`user_id`),
    CONSTRAINT `fk_project_member_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`),
    CONSTRAINT `fk_project_member_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '项目成员表';

CREATE TABLE IF NOT EXISTS `task`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务 ID',
    `project_id`    BIGINT       NOT NULL                COMMENT '所属项目 ID',
    `task_name`     VARCHAR(100) NOT NULL                COMMENT '任务标题',
    `description`   VARCHAR(2000)         DEFAULT NULL   COMMENT '任务描述',
    `priority`      VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM' COMMENT '优先级：HIGH 高，MEDIUM 中，LOW 低',
    `status`        VARCHAR(20)  NOT NULL DEFAULT 'TODO' COMMENT '状态：TODO 待开始，DOING 进行中，DONE 已完成',
    `assignee_id`   BIGINT                DEFAULT NULL   COMMENT '负责人用户 ID，允许为空（待认领）',
    `creator_id`    BIGINT       NOT NULL                COMMENT '创建人用户 ID',
    `due_date`      DATETIME              DEFAULT NULL   COMMENT '截止时间，逾期预警据此计算',
    `complete_time` DATETIME              DEFAULT NULL   COMMENT '实际完成时间',
    `deleted`       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 未删除，1 已删除',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_project` (`project_id`),
    KEY `idx_task_assignee` (`assignee_id`),
    KEY `idx_task_status_due` (`status`, `due_date`),
    CONSTRAINT `fk_task_project` FOREIGN KEY (`project_id`) REFERENCES `project` (`id`),
    CONSTRAINT `fk_task_assignee` FOREIGN KEY (`assignee_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_task_creator` FOREIGN KEY (`creator_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '任务表';

CREATE TABLE IF NOT EXISTS `task_history`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `task_id`     BIGINT       NOT NULL                COMMENT '任务 ID',
    `operator_id` BIGINT       NOT NULL                COMMENT '操作人用户 ID',
    `action`      VARCHAR(20)  NOT NULL                COMMENT '动作：CREATE 创建，UPDATE 修改，STATUS 状态流转，ASSIGN 分派，COMMENT 评论，DELETE 删除',
    `field_name`  VARCHAR(50)           DEFAULT NULL   COMMENT '被修改的字段名，非字段类动作为空',
    `old_value`   VARCHAR(500)          DEFAULT NULL   COMMENT '修改前的值',
    `new_value`   VARCHAR(500)          DEFAULT NULL   COMMENT '修改后的值',
    `remark`      VARCHAR(500)          DEFAULT NULL   COMMENT '补充说明，如评论内容摘要',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_history_task` (`task_id`, `create_time`),
    CONSTRAINT `fk_task_history_task` FOREIGN KEY (`task_id`) REFERENCES `task` (`id`),
    CONSTRAINT `fk_task_history_operator` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '任务操作历史表';

CREATE TABLE IF NOT EXISTS `task_comment`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `task_id`     BIGINT       NOT NULL                COMMENT '任务 ID',
    `user_id`     BIGINT       NOT NULL                COMMENT '评论人用户 ID',
    `content`     VARCHAR(1000) NOT NULL               COMMENT '评论内容',
    `deleted`     TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0 未删除，1 已删除',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_comment_task` (`task_id`, `create_time`),
    CONSTRAINT `fk_task_comment_task` FOREIGN KEY (`task_id`) REFERENCES `task` (`id`),
    CONSTRAINT `fk_task_comment_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '任务评论表';

CREATE TABLE IF NOT EXISTS `sys_config`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `config_key`   VARCHAR(100) NOT NULL                COMMENT '配置项键，如 warning.threshold.hours',
    `config_value` VARCHAR(500) NOT NULL                COMMENT '配置项值，统一按字符串保存',
    `config_name`  VARCHAR(100) NOT NULL                COMMENT '配置项名称，用于后台展示',
    `remark`       VARCHAR(200)          DEFAULT NULL   COMMENT '配置说明',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_config_key` (`config_key`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COMMENT = '系统配置表';

INSERT INTO `sys_config` (`config_key`, `config_value`, `config_name`, `remark`) VALUES
    ('warning.threshold.hours', '24', '临期预警阈值（小时）', '任务距截止时间不足该小时数时标记为"即将到期"'),
    ('task.default.page.size',  '10', '任务列表默认分页大小', '任务查询接口未显式传 size 时使用'),
    ('system.notice',           '',   '系统公告',             '登录后展示在首页顶部，留空表示不展示')
ON DUPLICATE KEY UPDATE
    `config_name` = VALUES(`config_name`),
    `remark`      = VALUES(`remark`);
