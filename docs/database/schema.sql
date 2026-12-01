-- 创建数据库
CREATE DATABASE IF NOT EXISTS exam_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE exam_system;

-- 1. 题目表 (questions)
CREATE TABLE IF NOT EXISTS questions (
    id VARCHAR(36) PRIMARY KEY,
    type VARCHAR(20) NOT NULL,
    stem MEDIUMTEXT NOT NULL,
    reference_answer MEDIUMTEXT NOT NULL,
    total_score INT NOT NULL,
    status VARCHAR(20) DEFAULT 'DRAFT',
    created_by VARCHAR(36) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    -- 修改点 2：增加 status 枚举约束
    CONSTRAINT chk_question_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED'))
);

-- 2. 评分点表 (rubrics)
CREATE TABLE IF NOT EXISTS rubrics (
    id VARCHAR(36) PRIMARY KEY,
    question_id VARCHAR(36) NOT NULL,
    -- 修改点 2：由 VARCHAR(255) 改为 TEXT，与 Contract 一致，支持长文本
    description TEXT NOT NULL, 
    score INT NOT NULL,
    sort_order INT DEFAULT 0,
    FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE,
    -- 修改点 2：增加 score >= 0 约束
    CONSTRAINT chk_rubric_score CHECK (score >= 0)
);

-- 3. 试卷表 (papers)
CREATE TABLE IF NOT EXISTS papers (
    id VARCHAR(36) PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    status VARCHAR(20) DEFAULT 'DRAFT',
    total_score INT NOT NULL,
    start_at DATETIME,
    end_at DATETIME,
    published_at DATETIME,
    created_by VARCHAR(36) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 4. 试卷题目快照表 (paper_items) - 核心（ADR-001要求）
CREATE TABLE IF NOT EXISTS paper_items (
    id VARCHAR(36) PRIMARY KEY,
    paper_id VARCHAR(36) NOT NULL,
    question_id VARCHAR(36) NOT NULL,
    type_snapshot VARCHAR(20) NOT NULL,
    stem_snapshot MEDIUMTEXT NOT NULL,
    reference_answer_snapshot MEDIUMTEXT NOT NULL,
    rubric_json_snapshot JSON NOT NULL,
    total_score_snapshot INT NOT NULL,
    -- 修改点 3：补充 Contract 2.3 要求的单题分值字段
    score INT NOT NULL, 
    sort_order INT DEFAULT 0,
    UNIQUE KEY uk_paper_question (paper_id, question_id),
    FOREIGN KEY (paper_id) REFERENCES papers(id) ON DELETE CASCADE,
    -- 补充单题分值 >= 0 约束
    CONSTRAINT chk_paper_item_score CHECK (score >= 0)
);

--答卷与评分结果相关表将在后续issue中补充
