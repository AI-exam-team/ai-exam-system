# MVP2 复杂任务人工边界（迁移、并发、定时幂等、状态机）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.1（第 13 周汇总稿） |
| 状态 | 待评审 |
| 日期 | 2026-12-23 |
| 主笔 | 左恩东（spec 一致性与格式） |
| 汇总 | 李昕彤（组长 / 集成与契约） |
| 依据 | `adr/ADR-001`、`ADR-002`、`ADR-003`、`ADR-004`、`ADR-005`、`spec/module-01~03`、`spec/contract-v0.3.md`、`spec/mvp2-scope.md`、`plans/mvp2-plan.md` |

> 定位：为 `plans/mvp2-plan.md` 的 T13 起任务标注「人工边界」列提供依据。每条边界均可回指 ADR 编号或 module-0X 的 AC；错误码只写已登记项，不新造。

---

## 一、迁移边界（对应 T13 前置任务）

**核心约束**：迁移任务单独前置，必须写回滚；持久层切换不破坏 P0 已通过评审的 JDBC 地基。

1. **持久层并存**：qbank 从 P0 的 JDBC 地基迁到 JPA，二者共用同一数据源，不建第二套连接池、不引入第二数据库。（ADR-005 条款 2）
2. **schema 唯一来源**：`spring.jpa.hibernate.ddl-auto=none`，`docs/database/schema.sql` 是唯一建表来源，JPA 不得建表或改表。（ADR-005 条款 2）
3. **profile 边界**：默认 / test 通过 YAML 条件文档排除 `DataSourceAutoConfiguration`、`HibernateJpaAutoConfiguration`、`DataJpaRepositoriesAutoConfiguration` 三项；`dev` / `demo` 不写排除项，恢复 JPA。（ADR-005 条款 3.1）
4. **Bean 装配边界**：qbank 依赖 Repository / DataSource 的 `@Service` / `@RestController` / `@Configuration` 加 `@Profile({"dev","demo"})`，默认 profile 只留无持久化骨架，保证 `AuthIT` / `DefaultProfileContextIT` 无库启动。（ADR-005 条款 3.2）
5. **迁包规则**：`com.exam.*` 全删，统一 `com.aiexam.modules.qbank.*`，先建新再删旧；检索 `com.exam.` 须为 0 处。（ADR-005 条款 4）
6. **回滚**：删除 `AiExamApplication` 上的静态 `@SpringBootApplication(exclude=...)`，改为 YAML 条件文档；回滚即恢复静态排除——静态排除无法被 profile 恢复，这是迁移必须写明的回滚路径。（ADR-005 条款 3.1）
7. **快照列数据迁移**：`paper_items` 新增 5 个快照列（`type_snapshot`、`stem_snapshot`、`reference_answer_snapshot`、`rubric_json_snapshot`、`total_score_snapshot`），约束 `UNIQUE(paper_id, question_id)`；历史试卷取快照不回源。（ADR-001 数据模型）
8. **旧数据兼容**：一快照模型——组卷时存基线快照，发布时冻结为正式快照（非两份），`CLOSED` 后仍保留；下游 exam / grading 只读快照，永不回源读 `questions` 最新内容。（ADR-001 决策 2/3）

---

## 二、并发边界

**核心约束**：禁止「先查状态再更新」的两步写法，一律用条件更新；唯一约束兜底。

1. **手动交卷并发（双击 / 重试）**：一方条件更新成功返回 200，另一方条件更新影响 0 行 → 重读返回 `409 EXAM_ALREADY_SUBMITTED`。（ADR-002 并发矩阵）
2. **手动交卷 vs 自动交卷（同时到达）**：先条件更新者成功；另一方兜底成功返回 409、兜底未成功返回 `403 EXAM_CLOSED`。（ADR-002 并发矩阵）
3. **并发创建答卷（首次进入）**：`uk_answer_sheet_paper_student (paper_id, student_id)` 唯一约束一方成功，另一方重读返回已有答卷 200，不返回 500。（ADR-002 并发矩阵 / 决策 1）
4. **AI 初评并发触发（重复点击 / 重试）**：`(answerSheetId, questionId)` 唯一 + PENDING 占位 + 条件更新，只有条件更新成功者调用 DeepSeek，防止并发双调用重复计费。（ADR-003 决策 1）
5. **教师复核 vs AI 迟到响应并发**：人工复核通过条件更新置当前尝试 `FAILED`、`lastErrorCode=AI_RESULT_DISCARDED`；迟到响应只记审计、不覆盖 `reviewedScore`，返回 `409 AI_RESULT_DISCARDED`。（ADR-003 决策 5）
6. **禁止两步写法**：「先查状态再更新」在并发下会双成功，一律用条件更新（`UPDATE ... WHERE status='DRAFT'`）。（ADR-002 决策 2）

---

## 三、定时幂等边界

**核心约束**：定时 / 重试类任务必须写幂等键；自动交卷用条件更新 + 唯一约束保证幂等。

1. **自动交卷主机制**：`@Scheduled(fixedDelay=30_000)` 扫描，单实例；用 `fixedDelay` 而非 `fixedRate`，避免重叠执行。（ADR-002 决策 4）
2. **幂等键**：`UPDATE ... WHERE status='DRAFT'` 条件更新，影响 0 行即已被迁移 → 重读返回 409 / 404。（ADR-002 决策 2）
3. **唯一约束**：`uk_answer_sheet_paper_student (paper_id, student_id)`，同一学生同一试卷最多一份答卷。（ADR-002 决策 1）
4. **请求兜底**：`endAt` 后学生调保存 / 交卷先做条件更新；兜底成功返回 409、未成功返回 `403 EXAM_CLOSED`。（ADR-002 决策 4）
5. **到期试卷枚举**：`findDuePapers(now)` 以到期 PUBLISHED 试卷为起点（含零答卷），扫描不需直接 JOIN qbank 的 papers 表。（ADR-004 决策 2）
6. **关闭幂等**：`markClosed` 已 CLOSED 时按幂等返回成功、不改字段；连续两次 markClosed 第二次不改字段不报错。（ADR-004 决策 1）
7. **关闭顺序**：先交完全部 DRAFT 答卷，再 markClosed；任一份失败本轮不关闭，避免 CLOSED 后无法再自动交卷。（ADR-002 决策 5 / ADR-004 决策 4）
8. **AI 幂等**：成功结果永久复用不重复调用；失败 ≠ 0 分；复用成功结果、PENDING 拒绝均不计数（每个 `(answerSheetId, questionId)` 最多 3 次实际模型调用）。（ADR-003 决策 2/3）

---

## 四、状态机边界

**核心约束**：所有含状态字段迁移的任务，写清每条流转的合法与非法分支 + 对应错误码。

1. **Paper（试卷）**：`DRAFT → PUBLISHED → CLOSED`。非 DRAFT 发布 / 重复发布 → `409 PAPER_NOT_DRAFT`。（ADR-004）
2. **Paper 发布校验链**：发布时校验 createdBy / items / totalScore / 时间窗口；空卷 `409 EMPTY_PAPER`、总分不符 `409 PAPER_SCORE_MISMATCH`、窗口非法 `409 INVALID_EXAM_WINDOW`。（ADR-004 决策 1）
3. **AnswerSheet（答卷）**：`DRAFT → SUBMITTED`，只允许一次；重复交卷 `409 EXAM_ALREADY_SUBMITTED`。（ADR-002）
4. **GradeResult（AI 初评）**：`aiStatus` 仅 `NOT_STARTED / PENDING / SUCCEEDED / FAILED` 四态；流转 `NOT_STARTED/FAILED → PENDING → SUCCEEDED/FAILED`；PENDING 中再触发 → `409 AI_GRADING_IN_PROGRESS`。（ADR-003 / module-03 §1.2）
5. **成绩逻辑状态**：`NOT_READY → READY → PUBLISHED`，非 AnswerSheet.status / Paper.status 的新枚举；READY 从现有数据推导、不单独持久化。（module-03 §1.2）
6. **成绩发布前置**：仅 Paper CLOSED + 至少 1 份 SUBMITTED + 全部逐题确认后可发布；未 CLOSED `409 PAPER_NOT_CLOSED`、无答卷 `409 NO_SUBMITTED_ANSWER_SHEETS`、未全复核 `409 GRADE_NOT_FULLY_REVIEWED`。（module-03 G-01 / AC-9）
7. **发布后锁定**：发布后锁定确认分，重复发布返回 200 + 原 `publishedAt`；发布后再改分 / 再触发 → `409 GRADES_ALREADY_PUBLISHED`（优先于复用）。（module-03 G-02 / FR-8）
8. **学生查分可见性**：发布前学生查询本人成绩 → `403 SCORE_NOT_PUBLISHED`（注意是 403，非 409）；发布后仅返回本人确认分、复核意见及汇总总分，不返回 aiScore / aiReason / rubricHits。（module-03 AC-11 / §6.1）

---

## 五、四类边界与 MVP2 任务的映射

| 边界类型 | 绑定任务 | 说明 |
| --- | --- | --- |
| 迁移 | T13（迁移任务单独前置）、T14、T15 | 验收含「迁移可执行、旧数据兼容、回滚可执行、MVP1 回归通过」；T13 必须先于业务开发 |
| 并发 | T17（首次进入）、T18（手动交卷）、T19（自动交卷竞争）、T20（AI 初评）、T22（复核 vs 迟到响应）、T23（发布事务） | 所有「同时到达」场景；禁止先查后写 |
| 定时幂等 | T19（自动交卷 + 请求兜底 + 关闭幂等）、T23（重复发布幂等） | 幂等键必填；T19 无 `scanId`，靠条件更新 + 唯一约束 + `markClosed` 天然幂等 |
| 状态机 | T14（Paper 受控命令）、T16（发布）、T17（答卷创建）、T18（交卷）、T19（自动关闭）、T20~T24（grading 各状态） | 写清合法 / 非法流转分支 + 错误码 |

## 六、变更记录

| 版本 | 日期 | 变更人 | 变更内容 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-23 | 左恩东 / 李昕彤 | 汇总四类复杂任务人工边界（迁移、并发、定时幂等、状态机）并映射到 T13–T24 |
