package com.aiexam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

/**
 * 默认不自动装配数据源；dev / demo profile 由 {@code DatabaseConfig} 手动装配。
 * 这样没有 MySQL 的单元/集成测试与 CI 仍可启动。
 */
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class AiExamApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiExamApplication.class, args);
    }
}
