-- 创建数据库
-- 库与表统一使用 utf8mb4_0900_ai_ci，与 MySQL 8 服务器默认排序规则一致，
-- 避免全新库建表时外键两列排序规则不一致报 3780。
CREATE DATABASE IF NOT EXISTS exam_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE exam_system;
SET NAMES utf8mb4;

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
-- 5. 答卷表 (answer_sheets) - ADR-002
-- 同一学生同一试卷最多一份答卷；交卷只允许条件更新 DRAFT -> SUBMITTED。
CREATE TABLE IF NOT EXISTS answer_sheets (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    paper_id VARCHAR(36) NOT NULL,
    student_id VARCHAR(36) NOT NULL,
    status VARCHAR(16) NOT NULL,
    started_at DATETIME(3) NOT NULL,
    submitted_at DATETIME(3) NULL,
    submit_type VARCHAR(8) NULL,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_answer_sheet_paper_student (paper_id, student_id),
    CONSTRAINT fk_answer_sheet_paper FOREIGN KEY (paper_id) REFERENCES papers(id),
    CONSTRAINT chk_answer_sheet_status CHECK (status IN ('DRAFT', 'SUBMITTED')),
    CONSTRAINT chk_answer_sheet_submit_type CHECK (submit_type IS NULL OR submit_type IN ('MANUAL', 'AUTO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 6. 答卷答案明细表 (answer_items)
-- 草稿保存可反复覆盖；交卷后只读。content 允许空字符串。
CREATE TABLE IF NOT EXISTS answer_items (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    answer_sheet_id VARCHAR(36) NOT NULL,
    question_id VARCHAR(36) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    saved_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_answer_item_sheet_question (answer_sheet_id, question_id),
    CONSTRAINT fk_answer_item_sheet FOREIGN KEY (answer_sheet_id) REFERENCES answer_sheets(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 7. 评分结果表 (grade_results) - ADR-003 §6（审计字段）/ contract §2.5
-- (answer_sheet_id, question_id) 唯一；AI 建议分与教师确认分同时保留，留痕不覆盖。
CREATE TABLE IF NOT EXISTS grade_results (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    answer_sheet_id VARCHAR(36) NOT NULL,
    question_id VARCHAR(36) NOT NULL,
    ai_status VARCHAR(16) NOT NULL,
    rubric_hits JSON NULL,
    ai_score INT NULL,
    ai_reason MEDIUMTEXT NULL,
    -- ADR-003 §6：AI 调用审计字段（原响应只存脱敏正文，不含密钥/地址）
    model_name VARCHAR(64) NULL,
    prompt_version VARCHAR(64) NULL,
    raw_response MEDIUMTEXT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    current_attempt INT NOT NULL DEFAULT 0,
    last_error_code VARCHAR(64) NULL,
    requested_by VARCHAR(36) NULL,
    requested_at DATETIME(3) NULL,
    reviewed_score INT NULL,
    review_comment MEDIUMTEXT NULL,
    reviewed_by VARCHAR(36) NULL,
    reviewed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_grade_result_sheet_question (answer_sheet_id, question_id),
    CONSTRAINT fk_grade_result_sheet FOREIGN KEY (answer_sheet_id) REFERENCES answer_sheets(id) ON DELETE CASCADE,
    CONSTRAINT chk_grade_ai_status CHECK (ai_status IN ('NOT_STARTED', 'PENDING', 'SUCCEEDED', 'FAILED')),
    CONSTRAINT chk_grade_ai_score CHECK (ai_score IS NULL OR ai_score >= 0),
    CONSTRAINT chk_grade_attempt_count CHECK (attempt_count >= 0),
    CONSTRAINT chk_grade_current_attempt CHECK (current_attempt >= 0),
    CONSTRAINT chk_grade_reviewed_score CHECK (reviewed_score IS NULL OR reviewed_score >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 8. 成绩发布记录表 (grade_publications) - module-03 G-06
-- 每张试卷最多一条发布记录；成绩本身由各题 reviewed_score 汇总，不建独立成绩表。
CREATE TABLE IF NOT EXISTS grade_publications (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    paper_id VARCHAR(36) NOT NULL,
    published_at DATETIME(3) NOT NULL,
    published_by VARCHAR(36) NOT NULL,
    UNIQUE KEY uk_grade_publication_paper (paper_id),
    CONSTRAINT fk_grade_publication_paper FOREIGN KEY (paper_id) REFERENCES papers(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
