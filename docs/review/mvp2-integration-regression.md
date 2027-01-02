# MVP2 集成与回归记录（mvp2-integration-regression）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.2（第 15 周封版稿，W1 实测已回填） |
| 日期 | 2027-01-02 |
| 执行人 | 组长（集成与契约，代跑 W1 实测） |
| 复核 | 孙宇萱（待复核） |
| 基于提交 | `main` `a189925` |
| 依据 | 课程第 15 周检查表、`docs/review/project-freeze.md`、`docs/review/mvp2-regression-evidence.md`（PR #115） |

---

## 1. 封版范围

- **封版范围**：`main` 已合并的 T1（建库建表）、T2（登录/JWT）、T3（建题、校验、激活、列表）、T13（迁移执行与回滚记录）、T14（qbank 内部端口四端口 + 单测），以及对应契约/计划/评审文档。
- **未实现、不在封版范围**：T4 组卷（PR #87 已关闭未合并）、T5–T12（MVP1 任务 #43–#50，已标注 `deferred`）、T15–T24（MVP2 任务，未开始）；无前端页面、无部署地址。
- T14 为进程内端口（`@Profile({"dev","demo"})`，无 HTTP 端点），不影响本文件 §3 的集成链路。
- 演示数据：`docs/database/seed-qbank.sql`（2 题、4 评分点）；全量样本 `docs/database/seed-full.sql`（2 题、4 评分点、1 卷、2 试卷题）。

## 2. 合并 PR 清单（截至 `a189925`）

### 2.1 代码与基础设施

| PR | 任务 | 内容 | 合并日期 |
| --- | --- | --- | --- |
| #71 | T1 | 建库建表与迁移（`schema.sql`） | 2026-12-03 |
| #74 | — | CI workflow（Maven 构建与测试） | 2026-12-03 |
| #75 | T2 | 登录与 JWT 鉴权及 AuthIT 验收测试 | 2026-12-03 |
| #80 | P0 | JDBC/MySQL 接入与答卷评分表补齐 | 2026-12-06 |
| #102 | T3 | 题目与评分点录入、模糊词拦截、激活、我的题目 | 2026-12-12 |
| #112 | T14 | qbank 内部端口 `markPublished`/`markClosed`/`findDuePapers`/`getPaperSnapshot` + 16 个单测 | 2026-12-31 |

### 2.2 契约、记录与验收文档

| PR | 内容 | 合并日期 |
| --- | --- | --- |
| #86 / #101 | 第 11 周五份验收文档与模块主笔口径 | 2026-12-06 / 2026-12-13 |
| #107 | 第 13 周 MVP2 增量 AC、任务计划与人工边界 | 2026-12-25 |
| #111 | T13 迁移执行记录与门禁结论 | 2026-12-29 |
| #113 | 第 14 周 MVP2 Agent 上下文规则与跨模块初检记录 | 2026-12-29 |
| #114 | 契约登记 `PAPER_NOT_PUBLISHED` 候选错误码 | 2026-12-31 |
| #115 | 第 14 周 MVP2 回归证据汇总（T13 8 项 + T14 16 项） | 2027-01-02 |

## 3. 集成链路步骤表

> 环境：JDK 21（Adoptium 21.0.13.1）、Maven 3.9.16（`-Dmaven.repo.local=D:\maven\.m2\repository`）、MySQL 8（Docker Compose，宿主 3307，容器 `ai-exam-mysql` healthy）、`dev` profile 启动（`DB_SEED_LOCATION=docs/database/seed-qbank.sql`），`http://127.0.0.1:8080`。
> “实际”列为 2027-01-02 实测结果（本机一次性执行，未留存截图文件；原始输出见下表文字记录）。

| 步骤 | 操作 | 预期 | 实际（2027-01-02 实测） | 证据 | 对应 AC |
| --- | --- | --- | --- | --- | --- |
| 0 | 启动 MySQL 与 `dev` profile 应用 | 日志出现 `Tomcat started on port 8080` 与 schema/seed 执行日志 | 通过：容器 `ai-exam-mysql` 为 healthy；日志 17:08:33 出现 `Tomcat started on port 8080`、`Started AiExamApplication`、`执行 schema 脚本：docs/database/schema.sql`、`执行 seed 脚本：docs/database/seed-qbank.sql` | `docker compose ps`、应用启动日志 | S1 |
| 1 | 教师登录 `POST /api/v1/auth/login` | 200，返回 JWT 与 `role=TEACHER` | 200，`role=TEACHER`，`userId=t-1`（token 脱敏） | 响应体 | `module-02 AC-9` |
| 2 | 无 token `GET /api/v1/questions` | 401 `UNAUTHORIZED` | 401 `{"code":"UNAUTHORIZED","message":"未登录或凭证失效"}` | 响应 | `module-02 AC-9` |
| 3 | 学生 token `GET /api/v1/questions` | 403 `FORBIDDEN` | 403 `{"code":"FORBIDDEN","message":"仅教师可操作题目"}` | 响应 | `module-02 AC-9` |
| 4 | 建题 `POST /api/v1/questions`（2 个评分点，总分=分值之和） | 201，`status=DRAFT`；`questions`/`rubrics` 新增行 | 201，`status=DRAFT`、`createdBy=t-1`；建题前 questions/rubrics = 2/4，建题后 = 3/6（另一次复测 201 后为 4/8） | 响应 + DB 计数 | `module-01 AC-1` |
| 5 | 模糊词：评分点描述含“等等” | 409 `RUBRIC_DESCRIPTION_VAGUE`；DB 行数不变（事务回滚） | 409 `RUBRIC_DESCRIPTION_VAGUE`（评分点描述包含不可判定表述）；无新增行 | 响应 + DB 计数 | `module-01 AC-2` |
| 6 | 分值不符：评分点之和 ≠ 总分 | 409 `RUBRIC_SCORE_MISMATCH`；DB 行数不变 | 409 `RUBRIC_SCORE_MISMATCH`（评分点分值之和与题目总分不一致）；无新增行 | 响应 + DB 计数 | `module-01 AC-3` |
| 7 | 激活 `POST /api/v1/questions/{id}/activate` | 200，`status` `DRAFT`→`ACTIVE` | 200，`status=ACTIVE`；DB `status` 由 `DRAFT` 变为 `ACTIVE`（题目 id `e38a3edc-7f20-442b-9662-dbaa7a8756fc`） | 响应 + DB 查询 | `module-01 AC-1` |
| 8 | 重复激活同一题 | 409 `QUESTION_NOT_ACTIVATABLE`（幂等保护） | 409 `QUESTION_NOT_ACTIVATABLE`（仅 DRAFT 状态的题目可激活） | 响应 | `module-01 AC-1` |
| 9 | 我的题目 `GET /api/v1/questions` | 200，列表含新题 | 200，列表含新题（`status=ACTIVE`，含 2 个评分点）与 2 道 seed 题，共 3 条 | 响应体 | `module-01 AC-1` |
| 10 | 数据层校验：`docs/review/assets/V__13__qbank_migration.sql`（`missing_snapshot_rows`、`DESC paper_items`）、`SHOW TABLES`（8 表）、seed 计数 | 校验 SQL 可执行；8 表可读；seed 计数与 `seed-qbank.sql` 一致 | `missing_snapshot_rows=0`；`DESC paper_items` 显示 5 个快照列齐全；`SHOW TABLES` 8 表可读；计数 questions=4 / rubrics=8 / papers=1 / paper_items=2（papers/paper_items 来自容器初始化 `seed-full.sql`） | SQL 输出 | 迁移 M-1、`AC-B1` |

## 4. 全量回归结果

### 4.1 自动化测试

- 命令：`mvn test`（JDK 21，默认 profile；`-Dmaven.repo.local=D:\maven\.m2\repository`）
- 基线证据：`docs/review/mvp2-regression-evidence.md`（PR #115）记录 T13 基线 8 项 + T14 `PaperLifecycleServiceTest` 16 项 = **24 项**（`Failures: 0, Errors: 0, Skipped: 0`）。
- 测试类：`QuestionServiceTest`、`QuestionControllerTest`、`PaperLifecycleServiceTest`（默认 `mvn test`）；`AuthIT` 为需真实 MySQL 的独立验收测试，单独运行，不计入默认计数（AI-02）。
- **W1 重跑结果（2027-01-02 实测，Maven 3.9.16 / JDK 21.0.13.1）**：`Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`；分项：`PaperLifecycleServiceTest` 16、`QuestionServiceTest` 6、`QuestionControllerTest` 2。

### 4.2 手工用例

- 见 §3 步骤 1–10，共 10 条 curl / SQL 用例；失败分支（步骤 2/3/5/6/8）均已设计为必测项。

### 4.3 不适用 / 未实现范围

| 范围 | 结论 |
| --- | --- |
| T4 组卷、快照冻结（`module-01 AC-4`） | 未实现（PR #87 已关闭未合并）；T13 记录中的 `papers/paper_items` 计数仅为 seed 数据校验，不代表 T4 回归 |
| exam（T5–T7 / T16–T19，`module-02 AC-*`） | 不适用 / 未实现 |
| grading（T8–T12 / T20–T24，`module-03 AC-*`） | 不适用 / 未实现 |

## 5. 失败定位与结论

### 5.1 失败项

- 封版范围内集成链路（§3 步骤 0–10）与 `mvn test`：2027-01-02 实测全部通过，无失败项。
- 已知问题（P2，不影响演示）见 `docs/review/project-freeze.md` §4。

### 5.2 未实现清单（如实登记，不冒充通过）

| 项 | 跟踪 Issue | 说明 |
| --- | --- | --- |
| T4 组卷 DRAFT | #41（PR #87 已关闭未合并） | 未实现 |
| T5–T12 | #43–#50（标注 `deferred`） | 未实现 |
| T15–T24 | `plans/mvp2-plan.md` | 未开工 |
| 前端页面 / 部署地址 | — | 无前端；未部署，仅本地后端 API |

### 5.3 结论

- 本次封版为 **MVP1 子集（T1–T3 + T13/T14）**；已实现链路的集成步骤与回归证据以 §3/§4 为准。
- **MVP2 全链路未打通**，T4、T5–T12、T15–T24 未实现，不写作“全链路通过”；封版范围与已知问题见 `docs/review/project-freeze.md`。
- 封版状态：W1 实测结果已于 2027-01-02 回填 §3/§4 → W2 PR #116 已合并（`f52e578`）→ W3 已在 `f52e578` 打 `v1.0-freeze` Tag（哈希回填见 `docs/review/project-freeze.md`）。
