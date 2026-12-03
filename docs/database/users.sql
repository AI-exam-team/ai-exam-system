-- T2 登录与 JWT：用户账号表（#42）
-- 说明：当前 T2 使用内存实现联调；接入 JDBC 后按本表持久化。
USE exam_system;

CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(36) PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(16) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_users_username (username),
    CONSTRAINT chk_user_role CHECK (role IN ('TEACHER', 'STUDENT'))
);
