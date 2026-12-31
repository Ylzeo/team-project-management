package com.example.tpm.service.impl;

import com.example.tpm.service.SystemStatusService;
import com.example.tpm.vo.SystemStatusVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class SystemStatusServiceImpl implements SystemStatusService {

    private static final Logger log = LoggerFactory.getLogger(SystemStatusServiceImpl.class);

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String RECENT_CONDITION = ">= DATE_SUB(NOW(), INTERVAL 7 DAY)";

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;
    private final ApplicationContext applicationContext;
    private final String appName;
    private final String version;

    public SystemStatusServiceImpl(JdbcTemplate jdbcTemplate,
                                   DataSource dataSource,
                                   ApplicationContext applicationContext,
                                   @Value("${spring.application.name:team-project-management}") String appName,
                                   @Value("${tpm.version:1.0.0}") String version) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
        this.applicationContext = applicationContext;
        this.appName = appName;
        this.version = version;
    }

    @Override
    public SystemStatusVO currentStatus() {
        Instant startedAt = Instant.ofEpochMilli(applicationContext.getStartupDate());
        Runtime runtime = Runtime.getRuntime();
        long heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long heapMaxMb = runtime.maxMemory() / (1024 * 1024);

        String dbProduct = "未知";
        String dbVersion = "未知";
        boolean dbConnected = false;
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            dbProduct = metaData.getDatabaseProductName();
            dbVersion = metaData.getDatabaseProductVersion();
            dbConnected = connection.isValid(2);
        } catch (Exception e) {

            log.warn("采集数据库运行状态失败：{}", e.getMessage());
        }

        return new SystemStatusVO(
                appName,
                version,
                LocalDateTime.ofInstant(startedAt, ZoneId.systemDefault()).format(TIME_FORMATTER),
                formatUptime(Duration.between(startedAt, Instant.now())),
                System.getProperty("java.version"),
                System.getProperty("os.name") + " " + System.getProperty("os.arch"),
                runtime.availableProcessors(),
                heapUsedMb,
                heapMaxMb,
                dbProduct,
                dbVersion,
                dbConnected,
                countTotals(),
                countRecent());
    }

    private SystemStatusVO.Counts countTotals() {
        long users = count("SELECT COUNT(*) FROM sys_user WHERE deleted = 0");
        long admins = count("""
                SELECT COUNT(*)
                FROM sys_user u
                INNER JOIN sys_user_role ur ON ur.user_id = u.id
                INNER JOIN sys_role r ON r.id = ur.role_id
                WHERE r.role_code = 'ADMIN' AND u.status = 1 AND u.deleted = 0
                """);
        long teams = count("SELECT COUNT(*) FROM team WHERE deleted = 0 AND status = 1");
        long projects = count("SELECT COUNT(*) FROM project WHERE deleted = 0");
        long tasks = count("SELECT COUNT(*) FROM task WHERE deleted = 0");
        long comments = count("SELECT COUNT(*) FROM task_comment WHERE deleted = 0");
        return new SystemStatusVO.Counts(users, admins, teams, projects, tasks, comments);
    }

    private SystemStatusVO.Recent countRecent() {
        return new SystemStatusVO.Recent(
                count("SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND create_time " + RECENT_CONDITION),
                count("SELECT COUNT(*) FROM team WHERE deleted = 0 AND create_time " + RECENT_CONDITION),
                count("SELECT COUNT(*) FROM project WHERE deleted = 0 AND create_time " + RECENT_CONDITION),
                count("SELECT COUNT(*) FROM task WHERE deleted = 0 AND create_time " + RECENT_CONDITION));
    }

    private long count(String sql) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value == null ? 0L : value;
    }

    private String formatUptime(Duration duration) {
        long totalMinutes = Math.max(duration.toMinutes(), 0);
        long days = totalMinutes / (60 * 24);
        long hours = totalMinutes % (60 * 24) / 60;
        long minutes = totalMinutes % 60;
        if (days > 0) {
            return days + " 天 " + hours + " 小时 " + minutes + " 分钟";
        }
        if (hours > 0) {
            return hours + " 小时 " + minutes + " 分钟";
        }
        return minutes + " 分钟";
    }
}
