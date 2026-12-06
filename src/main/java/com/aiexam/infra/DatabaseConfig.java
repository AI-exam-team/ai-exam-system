package com.aiexam.infra;

import java.sql.Connection;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * 第 11 周 P0 地基：dev / demo profile 下的 MySQL 数据源与建表初始化（#79）。
 *
 * <p>默认 profile 不装配数据源；{@code DataSourceAutoConfiguration} 已在
 * {@code application.yml} 中全局排除，避免没有 MySQL 时测试与 CI 启动失败。
 *
 * <p>数据源账号、口令与 JWT 密钥全部通过环境变量注入，仓库不保存任何明文密钥。
 */
@Configuration
@Profile({"dev", "demo"})
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);

    @Bean
    public DataSource dataSource(
            @Value("${app.db.url}") String url,
            @Value("${app.db.username}") String username,
            @Value("${app.db.password}") String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(5);
        config.setPoolName("ai-exam-db");
        return new HikariDataSource(config);
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * 启动时执行 schema；配置了 seed 时继续执行 seed。脚本可重复执行。
     */
    @Bean
    public ApplicationRunner databaseInitializer(
            DataSource dataSource,
            @Value("${app.db.schema-location}") String schemaLocation,
            @Value("${app.db.seed-location:}") String seedLocation) {
        return args -> {
            try (Connection connection = dataSource.getConnection()) {
                runScript(connection, schemaLocation, "schema");
                if (seedLocation != null && !seedLocation.isBlank()) {
                    runScript(connection, seedLocation, "seed");
                }
            }
        };
    }

    private void runScript(Connection connection, String location, String kind) {
        Resource resource = new FileSystemResource(location);
        if (!resource.exists()) {
            throw new IllegalStateException(kind + " SQL 脚本不存在：" + location
                    + "（请从仓库根目录启动，或通过环境变量指定绝对路径）");
        }
        log.info("执行 {} 脚本：{}", kind, location);
        ScriptUtils.executeSqlScript(connection, resource);
    }
}
