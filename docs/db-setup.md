# 数据库本地运行说明（第 11 周 P0 地基，Issue #79）

默认 profile **不连接数据库**；只有 `dev` / `demo` profile 会装配 MySQL 数据源。
这样现有 `AuthIT` 与 CI 在没有 MySQL 的环境下仍可运行。

## 1. 环境变量

| 环境变量 | 必填 | 说明 |
| --- | --- | --- |
| `DB_URL` | 否 | 默认 `jdbc:mysql://localhost:3306/exam_system?...`；可指向其他主机/端口 |
| `DB_USERNAME` | 是 | 数据库账号 |
| `DB_PASSWORD` | 是 | 数据库口令；仓库不保存任何明文口令 |
| `DB_SCHEMA_LOCATION` | 否 | 默认 `docs/database/schema.sql`，相对仓库根目录 |
| `DB_SEED_LOCATION` | 否 | 为空不执行 seed；示例 `docs/database/seed-qbank.sql` |
| `AUTH_JWT_SECRET` | 是 | JWT 签名密钥，至少 32 字节 |
| `APP_BOOTSTRAP_TEACHER_USERNAME` / `APP_BOOTSTRAP_TEACHER_PASSWORD` | 是 | 演示教师账号（内存） |
| `APP_BOOTSTRAP_STUDENT_USERNAME` / `APP_BOOTSTRAP_STUDENT_PASSWORD` | 是 | 演示学生账号（内存） |

> 口令与密钥只通过环境变量注入，**不得写入仓库、脚本或文档**。
>
> 自定义 `DB_URL` 时请保留 `createDatabaseIfNotExist=true`（或先手工建库），
> 否则 Hikari 在 schema 执行前就会因 “Unknown database” 启动失败。

## 2. 启动（从仓库根目录）

```bash
export DB_URL='jdbc:mysql://localhost:3306/exam_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8'
export DB_USERNAME='your_user'
export DB_PASSWORD='your_password'
export DB_SEED_LOCATION='docs/database/seed-full.sql'
export AUTH_JWT_SECRET='replace-with-at-least-32-bytes-secret'
export APP_BOOTSTRAP_TEACHER_USERNAME='teacher1'
export APP_BOOTSTRAP_TEACHER_PASSWORD='replace-me'
export APP_BOOTSTRAP_STUDENT_USERNAME='student1'
export APP_BOOTSTRAP_STUDENT_PASSWORD='replace-me'

mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

`demo` profile 的配置与 `dev` 一致，演示时改用 `-Dspring-boot.run.profiles=demo` 即可。

启动时会依次执行：

1. `docs/database/schema.sql`：建库、建表、可重复执行（`CREATE ... IF NOT EXISTS`）。
2. `docs/database/seed-full.sql` 或 `seed-qbank.sql`（若配置）：可重复执行。

## 2.1 用 Docker Compose 起 MySQL（推荐）

仓库根目录提供 `docker-compose.yml`，默认把容器 3306 映射到宿主机 **3307**，避免与本机 MySQL 冲突。

```bash
export MYSQL_ROOT_PASSWORD='<本地口令>'
docker compose up -d
docker compose ps          # 等待 healthy
docker compose down -v     # 彻底重置演示数据
```

首次启动会自动执行 `docs/database/schema.sql` 与 `docs/database/seed-full.sql`。
应用侧使用：

```bash
export DB_URL='jdbc:mysql://127.0.0.1:3307/exam_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8'
export DB_USERNAME=root
export DB_PASSWORD="$MYSQL_ROOT_PASSWORD"
```

## 3. 种子脚本

| 脚本 | 内容 | 用途 |
| --- | --- | --- |
| `docs/database/seed-qbank.sql` | 2 道题 + 4 个评分点 | T3/T4 演示的最小数据 |
| `docs/database/seed-full.sql` | 题库 + 1 张窗口内的 `PUBLISHED` 试卷（2 题，总分 30） | T6/T7 演示；每次执行刷新时间窗口 |

两个脚本均使用 `INSERT IGNORE` / `ON DUPLICATE KEY UPDATE`，可重复执行。

## 4. 演示前重置

```bash
# 停掉进程后重新执行 seed 即可；如需彻底清空，按外键顺序 truncate：
mysql -u "$DB_USERNAME" -p exam_system <<'SQL'
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE grade_publications;
TRUNCATE TABLE grade_results;
TRUNCATE TABLE answer_items;
TRUNCATE TABLE answer_sheets;
TRUNCATE TABLE paper_items;
TRUNCATE TABLE papers;
TRUNCATE TABLE rubrics;
TRUNCATE TABLE questions;
SET FOREIGN_KEY_CHECKS = 1;
SQL
```

随后重新启动应用，schema 与 seed 会自动执行。

## 5. 表结构说明

| 表 | 依据 |
| --- | --- |
| `answer_sheets` | `adr/ADR-002-exam-submit-idempotency.md`；`(paper_id, student_id)` 唯一 |
| `answer_items` | 答卷答案明细；`(answer_sheet_id, question_id)` 唯一 |
| `grade_results` | `adr/ADR-003-grading-ai-invocation-and-idempotency.md` §6（含 8 个 AI 调用审计字段）；`spec/contract-v0.1.md` §2.5 的评分与复核字段 |
| `grade_publications` | `spec/module-03-grading.md` G-06；每张试卷最多一条发布记录 |

> 成绩不建独立表：`finalScore` 由各题 `reviewed_score` 汇总，避免双写。

### 5.1 已有库升级（本次新增审计字段）

`schema.sql` 使用 `CREATE TABLE IF NOT EXISTS`，**不会**给已存在的 `grade_results` 补列。
本地库若创建于本次变更之前，先执行以下语句（或 `docker compose down -v` 重建数据卷）：

```sql
ALTER TABLE grade_results
    ADD COLUMN model_name VARCHAR(64) NULL,
    ADD COLUMN prompt_version VARCHAR(64) NULL,
    ADD COLUMN raw_response MEDIUMTEXT NULL,
    ADD COLUMN attempt_count INT NOT NULL DEFAULT 0,
    ADD COLUMN current_attempt INT NOT NULL DEFAULT 0,
    ADD COLUMN last_error_code VARCHAR(64) NULL,
    ADD COLUMN requested_by VARCHAR(36) NULL,
    ADD COLUMN requested_at DATETIME(3) NULL,
    ADD CONSTRAINT chk_grade_attempt_count CHECK (attempt_count >= 0),
    ADD CONSTRAINT chk_grade_current_attempt CHECK (current_attempt >= 0);
```

## 6. 实测记录（2026-12-05）

环境：MySQL Community Server 8.0.46（Windows x64，本机 `127.0.0.1:3308`，独立临时数据目录，服务器排序规则 `utf8mb4_0900_ai_ci`）。

- **全新库复现**：`DROP DATABASE IF EXISTS exam_system` 后连续执行 `schema.sql` 3 次，退出码均为 0；8 张表创建成功，外键无 3780 错误。
- **排序规则一致**：库默认排序规则为 `utf8mb4_0900_ai_ci`，8 张表均为 `utf8mb4_0900_ai_ci`。
- **seed 可重复**：`seed-full.sql` 连续执行 2 次成功；数据量稳定为题目 2、评分点 4、试卷 1、试卷题目 2。
- **约束验证**：重复答卷 1062、无效试卷外键 1452、非法 `ai_status` 3819、重复发布记录 1062，均按预期拒绝。
- **demo profile 启动**：自动执行 schema，Hikari 连接正常；登录 200（TEACHER），携带 JWT 访问试卷 200，无 Token 401。
- **dev 与 demo 一致**：`application-demo.yml` 与 `application-dev.yml` 的 `app.db.*` / `app.auth.*` 配置项保持一致，仅注释示例不同；Issue #79 要求的 dev/demo 连接 MySQL 均已验证。

## 7. 已有库排序规则迁移

旧版 `schema.sql` 建库使用 `utf8mb4_unicode_ci`，而新表未显式指定排序规则，MySQL 8 会取 `utf8mb4_0900_ai_ci`，
导致 `answer_sheets.paper_id` / `grade_publications.paper_id` 与 `papers.id` 排序规则不一致，在全新库建表时报 3780。

本次已将库与全部 8 张表统一为 `utf8mb4_0900_ai_ci`。已有库升级二选一：

```sql
-- 方式 A：重建（本地/演示库推荐，数据可重新 seed）
DROP DATABASE exam_system;
-- 再执行 schema.sql 与 seed 脚本
```

```bash
# 方式 B：保留数据（导出 -> 按新 schema 重建 -> 回灌）
mysqldump -u "$DB_USERNAME" -p --databases exam_system > exam_system_backup.sql
mysql -u "$DB_USERNAME" -p -e 'DROP DATABASE exam_system;'
mysql -u "$DB_USERNAME" -p < docs/database/schema.sql
mysql -u "$DB_USERNAME" -p exam_system < exam_system_backup.sql
```

> 不建议直接对含外键的表逐张 `ALTER ... CONVERT TO`：外键两端的 `VARCHAR` 列必须同时保持同一排序规则，
> 逐表转换可能在中途触发 3780。重建或先导出再回灌更稳妥。

