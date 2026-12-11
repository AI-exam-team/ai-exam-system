# 第 6 组 MVP1 演示脚本（AI 智能考试系统）

> 依据教师第 11 周模板与《第十一周分工方案（轻量演示版）》；本文件由被验收方填写。演示形态：纯后端 API（curl + HTTP 状态码 + 响应体）。
> 状态：按第 11 周轻量演示方案维护（2026-12-10）。**本次展示范围**为已合并的 P0 + T2（步骤 1–2）；T3–T7 按实际进展选讲（T3/T4/T6 已在 12 月 9 日 main 6f544b0 实测返回 404），grading 不作必达项。**MVP1 功能范围未调整**，仍为 T1–T12（见 `plans/mvp1-plan.md` 第 2 节），未演示项记"未验证"，不写作"砍掉"。

## 1. 演示环境

| 项 | 内容 |
| --- | --- |
| 依赖 | JDK 21（`pom.xml` target）、Maven 3.9.9、Spring Boot 4.1.3 |
| 数据库 | Docker Compose MySQL 8（宿主端口 3307）；或本机 MySQL 8 |
| 启动 | `docker compose up -d` → 设置环境变量 → `mvn spring-boot:run -Dspring-boot.run.profiles=dev` |
| 访问地址 | `http://127.0.0.1:8080` |
| 演示数据 | `docs/database/seed-full.sql`：2 道题、4 个评分点、1 张窗口内 PUBLISHED 试卷、2 个试卷题 |
| 回滚方式 | ① `docker compose down -v && docker compose up -d` 重置数据；② `git reset --hard demo-tag` 回退代码；③ 重启应用 |
| 环境变量 | `AUTH_JWT_SECRET`、`APP_BOOTSTRAP_TEACHER_*`、`APP_BOOTSTRAP_STUDENT_*`、`DB_*`；仓库不含明文密钥 |

### 1.1 本机 MySQL 3307 核验命令（步骤 0 使用）

```bash
# 1) 容器状态：预期 mysql 为 healthy
docker compose ps

# 2) 首次启动的建表 / 种子日志（数据卷为空时由 MySQL 初始化执行）
docker compose logs mysql | grep -E "01-schema.sql|02-seed-full.sql"
# Windows PowerShell：docker compose logs mysql | Select-String "01-schema.sql|02-seed-full.sql"

# 3) 应用启动日志：预期出现 8080 监听与 schema/seed 执行记录
#    启动时设置 DB_SEED_LOCATION=docs/database/seed-full.sql 才会执行 seed
mvn spring-boot:run -Dspring-boot.run.profiles=dev | grep -E "Tomcat started on port 8080|执行 (schema|seed) 脚本"
# Windows PowerShell：... | Select-String "Tomcat started on port 8080|执行 (schema|seed) 脚本"

# 4) 库内预置数据查询（宿主端口 3307）
docker exec -it ai-exam-mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" exam_system -e \
  "SELECT COUNT(*) AS questions FROM questions;
   SELECT id, status, total_score FROM papers WHERE id='seed-paper-1';
   SELECT COUNT(*) AS paper_items FROM paper_items WHERE paper_id='seed-paper-1';
   SELECT COUNT(*) AS rubrics FROM rubrics;"
```

预期：`questions` ≥ 2、`seed-paper-1` 为 `PUBLISHED` / `total_score=30`、`paper_items=2`、`rubrics=4`。任一不符时先 `docker compose down -v && docker compose up -d` 重置后再演示。

## 2. 演示分工（第 11 周轻量演示方案）

| 环节 | 负责人 | 内容 |
| --- | --- | --- |
| 总协调 / 环境与资料 | 李昕彤 | 演示顺序、环境自检、资料与回滚说明 |
| 建题与组卷（T3/T4） | 周裔 | 说明当前进展；仅展示已验证内容 |
| 发布、进入 / 草稿、交卷（T5–T7） | 钱斓轩 | 说明当前进展；仅展示已验证内容 |
| grading 与 AI 复盘 | 王麒博 | 说明 grading 当前状态与已有 AI 幻觉记录 |
| spec 复盘 | 左恩东 | 说明已有 spec 问题与待评估事项 |
| 测试证据与复现 | 孙宇萱 | 汇总测试证据、环境与关键路径复现条件 |

## 3. 演示步骤

| 步骤 | 操作 | 预期结果 | 对应 AC | 负责人 | 证据 |
| --- | --- | --- | --- | --- | --- |
| 0 | `docker compose ps` 等待 `healthy`；启动应用 | 容器 healthy；应用 8080 启动（日志出现 `Tomcat started on port 8080`）；schema/seed 日志与库内预置数据核验通过 | S1 | 李昕彤 | `docker compose ps`、启动日志、seed 查询结果（命令见 §1.1） |
| 1 | 教师登录 `POST /api/v1/auth/login` | 200；返回 JWT 与 `role=TEACHER` | `module-02 AC-9` | 李昕彤 | 响应体（token 脱敏） |
| 2 | 无 token 访问 `GET /api/v1/papers/seed-paper-1`；学生访问教师接口 | 401 `UNAUTHORIZED`；403 `FORBIDDEN` | `module-02 AC-9` | 李昕彤 | 两次响应 |
| 3 | 建题：正常 / 评分点含模糊词 / 评分点分值≠总分 | 201；409 `RUBRIC_DESCRIPTION_VAGUE`；409 `RUBRIC_SCORE_MISMATCH` | `module-01 AC-1/2/3` | 周裔 | 三条响应（按 T3 实际进展） |
| 4 | 组卷保存 DRAFT（2–5 题） | 200；总分=各题汇总；快照字段完整 | `module-01 AC-4` | 周裔 | 响应 + 数据库查询（按 T4 实际进展） |
| 5 | 发布考试：正常 / 空卷 / 总分不符 / 窗口非法 | 200；409 `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` | `module-02 AC-1/8` | 钱斓轩 | 四条响应（按 T5 实际进展） |
| 6 | 学生首次进入 / 重复进入 / 窗口外进入 / 保存草稿 | 首次建卷 200；重复进入返回同一 `answerSheetId`；窗口外 403 `EXAM_NOT_STARTED` / `EXAM_CLOSED`；草稿保存 200 | `module-02 AC-2/3/7` | 钱斓轩 | 响应 + 数据库查询（按 T6 实际进展） |
| 7 | 手动交卷 / 重复交卷 / 交卷后保存草稿 | 200 置 `SUBMITTED`；409 `EXAM_ALREADY_SUBMITTED`；保存草稿 409 | `module-02 AC-4/6` | 钱斓轩 | 三条响应（按 T7 实际进展） |
| 8 | 可选：AI 初评 / 复核 / 发布成绩 / 学生查分 | 按 `module-03` AC | `module-03 AC-1~14` | 王麒博 | 待定；不作为必达项，未实现则记"未验证" |

## 4. 已实测的 T2 鉴权命令（可直接使用）

```bash
BASE=http://127.0.0.1:8080
# 教师登录（口令通过环境变量传入，不写入仓库）
curl -s -X POST "$BASE/api/v1/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"username\":\"$TEACHER_USERNAME\",\"password\":\"$TEACHER_PASSWORD\"}"

# 无 token：预期 401 UNAUTHORIZED
curl -s -w '\nHTTP:%{http_code}\n' "$BASE/api/v1/papers/seed-paper-1"

# 携带 JWT：预期 200
curl -s -w '\nHTTP:%{http_code}\n' \
  -H "Authorization: Bearer $TEACHER_TOKEN" \
  "$BASE/api/v1/papers/seed-paper-1"
```

## 5. 未覆盖说明

- 步骤 1–2（P0 + T2）为本周演示底座，优先保证可复现；12 月 9 日 main（6f544b0）实测登录、鉴权正常。
- T3–T7 的 curl、状态码与响应体按实际进展演示；12 月 9 日实测三种建题请求、组卷、窗口内创建答卷均返回 404，已登记为待修复项，本次不作必达项，未验证部分如实标记。
- T3–T7 仍属 MVP1 功能范围（`plans/mvp1-plan.md` T3–T7），本次仅缩小**展示范围**，不改变 MVP1 范围；与第 7 组记录人（#99 第 7 节）统一表述为「本次展示范围之外，未验证」。
- `module-02 AC-5`（到点自动交卷）、`AC-10/11`（前端重试、交卷不丢答案）无法用纯后端演示，记"未验证/说明"。
- `module-03` grading 本周可选、不作必达项；未实现时全部记"未验证"，进入补丁清单的后续候选。
