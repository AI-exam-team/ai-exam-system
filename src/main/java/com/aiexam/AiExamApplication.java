package com.aiexam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 默认 profile 不装配数据源（见 application.yml 的 on-profile 条件排除，ADR-005 §3.1）；
 * dev / demo 由 {@code DatabaseConfig} 手动装配数据源。
 */
@SpringBootApplication
public class AiExamApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiExamApplication.class, args);
    }
}
