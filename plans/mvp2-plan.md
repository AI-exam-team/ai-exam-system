# MVP2 任务计划（mvp2-plan）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.1（第 13 周汇总稿） |
| 状态 | 已评审（第 13 周汇总）；第 15 周封版：T13/T14 已 Done，T15–T24 未开始（见 §2.1 状态回填） |
| 日期 | 2026-12-23 |
| 负责人 | 李昕彤（组长 / 集成与契约） |
| 依据 | `spec/mvp2-scope.md` v0.1、`spec/module-01~03`、`spec/contract-v0.3.md`、`docs/architecture.md` §6.3/§6.5、`adr/ADR-001~005`、`docs/review/mvp2-task-boundaries.md`、Issue #106 |
| 评审人 | qbank 孙宇萱、exam 李昕彤、grading 左恩东；跨模块接口由集成负责人李昕彤评审 |

> 本文件是 MVP2 唯一任务清单，共 12 个任务（T13–T24），编号从 `T13` 起；迁移任务 `T13` 单独前置、必须可回滚。所有任务均绑定 `spec/mvp2-scope.md` 的增量 AC。

---

## 1. 使用规则

- 一个任务 = 一个可评审 PR；1–3 天可完成；无 AC 绑定的任务不得进看板。
- 每个任务绑定 1–2 条 AC，最多 3 条；AC 必须带模块前缀（如 `AC-B1`、`AC-E1`、`AC-G1`）。
- 分支名按 `docs/issue-{N}-...` / `feature/issue-{N}-...` 命名；MVP2 各任务 Issue 尚未创建，下表中 `<待建>` 在 Issue 创建后回填，不改变任务边界。
- 状态取值：`Backlog` / `This Week` / `In Progress` / `Review` / `Done`；`Done` 只由 PR 合并或明确验收结论触发。
- 跨模块变更先改 `spec/` / `adr/` 再实现；qbank 内部接口为进程内端口，签名冻结写入 `spec/mvp2-scope.md`，不写入 `openapi.yaml`。
- 人工边界以 `docs/review/mvp2-task-boundaries.md` 为准；定时/重试类任务必须在 AC 中写幂等键。

## 2. 任务表（八列）

| 任务编号 | 对应 AC | 任务描述 | 负责人 | 分支 | 依赖 | 人工边界 | 验收标准 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T13 | `AC-B1`、`AC-B3` | MVP2 迁移任务（前置）：快照一致性约束落地 + qbank 内部接口冻结 + qbank 持久层 JPA 迁移（ADR-005） | 周裔（qbank） | `feature/issue-<待建>-qbank-migration` | 无 | 迁移（前置、必须可回滚） | 迁移可重复执行；旧数据兼容；回滚可执行且可验证；MVP1 回归通过（引用补丁 #1 复查口径）；不破坏 P0 JDBC 地基与默认 profile 无库启动 |
| T14 | `AC-B3` | qbank 内部接口签名冻结与实现：`markPublished` / `markClosed` / `findDuePapers` / `getPaperSnapshot` | 周裔（qbank） | `feature/issue-<待建>-qbank-ports` | T13 | 状态机 + 迁移 | 三方签字签名表落 `spec/mvp2-scope.md`；`markPublished` 非 `DRAFT` 返回 409 `PAPER_NOT_DRAFT`；`markClosed` 对 `CLOSED` 幂等成功；exam 不直接写 `papers` 表 |
| T15 | `AC-B1`、`AC-B2` | qbank 组卷快照一致性校验与快照冻结隔离 | 周裔（qbank） | `feature/issue-<待建>-qbank-snapshot` | T13 | 迁移 + 状态机 | 5 个快照列与原题逐字段一致；`score` 与 `total_score = Σ score` 核对；事务回滚无半成品；改题后旧快照 `HEX()` 不变；篡改场景读取校验返回 409 候选错误码；不破坏 `module-01 AC-4` |
| T16 | `AC-E1` | 发布考试与时间窗口校验（`POST /api/v1/papers/{id}/publish`） | 钱斓轩（exam） | `feature/issue-<待建>-exam-publish` | T14、T15 | 状态机 | 成功返回 200 `Paper`，`status=PUBLISHED`，`publishedAt` 服务端时间；归属/角色/空卷/总分/窗口/非 DRAFT 校验返回对应错误码；失败保持 `DRAFT` 且不写窗口 |
| T17 | `AC-E2` | 学生进入考试页与创建/返回答卷（`GET /exams/{paperId}`、`POST /exams/{paperId}/answer-sheet`） | 钱斓轩（exam） | `feature/issue-<待建>-exam-enter` | T16 | 状态机 + 并发 | 进入页只读返回 `ExamDetail`（不含参考答案/评分点，不创建答卷）；创建答卷首次 201、已有 200；唯一约束保证一人一卷；非 `PUBLISHED` 返回 404，窗口外返回 403 |
| T18 | `AC-E3` | 手动交卷与全量答案事务（`POST /api/v1/answer-sheets/{id}/submit`） | 钱斓轩（exam） | `feature/issue-<待建>-exam-submit` | T17 | 并发 + 状态机 | 全量 `answers` 覆盖全部题目，未答传 `content:""`；同一事务 upsert `answer_items` + 条件更新 `answer_sheets`；重复提交 409 `EXAM_ALREADY_SUBMITTED`；窗口外按兜底返回 409/403；越权 403、不存在 404 |
| T19 | `AC-E4` | 到点自动交卷、请求兜底与关闭幂等 | 钱斓轩（exam） | `feature/issue-<待建>-exam-auto-submit` | T18、T14 | 定时幂等 + 并发 + 状态机 | 单实例 `fixedDelay=30s`、单批 200；`findDuePapers` 含零答卷；`submittedAt=endAt`、`submitType=AUTO`；全部交卷成功后 `markClosed`；任一份失败本轮不关闭、下一轮重试；请求兜底 409/403；重复扫描无副作用 |
| T20 | `AC-G1` | AI 初评成功路径与结果复用（`POST /api/v1/answer-sheets/{id}/questions/{questionId}/ai-grade`） | 王麒博（grading） | `feature/issue-<待建>-grading-ai-grade` | T18、T13 | 并发 + 状态机 | 仅 `SUBMITTED` 可初评；逐点评分、理由与建议分正确；成功结果永久复用；每 K 最多 3 次实际调用；重复触发不重复调用；草稿 409 `ANSWER_NOT_SUBMITTED`；并发 409 `AI_GRADING_IN_PROGRESS` |
| T21 | `AC-G2` | AI 输出校验与失败降级 | 王麒博（grading） | `feature/issue-<待建>-grading-fallback` | T20 | 并发 + 状态机 | 坏 JSON/缺字段/合计错 502 `AI_OUTPUT_INVALID`；越界优先 502 `AI_SCORE_OUT_OF_RANGE`；超时/上游失败 502 `AI_SERVICE_TIMEOUT` / `AI_SERVICE_UNAVAILABLE`；失败保留确认分；`attempt_count` 递增；耗尽 409 `AI_ATTEMPT_LIMIT_REACHED` |
| T22 | `AC-G3` | 教师逐题复核与迟到保护 | 王麒博（grading） | `feature/issue-<待建>-grading-review` | T21 | 并发 + 状态机 | 四种 AI 状态均可复核；连续复核取最新且 AI 原值不变；0/满分有效，越界 400 `INVALID_REVIEWED_SCORE`；抢先复核使 PENDING→FAILED，迟到 409 `AI_RESULT_DISCARDED` |
| T23 | `AC-G4` | 整场复核校验与统一发布成绩 | 王麒博（grading） | `feature/issue-<待建>-grading-publish` | T22 | 状态机 + 并发（事务原子） | 仅 Paper `CLOSED` + 至少 1 份已交卷 + 全部逐题确认可发布；未满足分别 409；P 表唯一 `paper_id`；重复发布 200 原 `publishedAt`；事务失败全回滚；`finalScore` 由 `reviewed_score` 汇总 |
| T24 | `AC-G5` | 学生本人查分与访问隔离（`GET /api/v1/my/grades/{paperId}`，路径待冻结） | 王麒博（grading） | `feature/issue-<待建>-grading-score-view` | T23 | 状态机 + 越权隔离 | 发布前 403 `SCORE_NOT_PUBLISHED`；发布后仅本人可见确认分、意见与总分；不含 AI 分、理由、评分点、参考答案及审计字段；失效 JWT 401；越权 403 `FORBIDDEN` |

### 2.1 任务状态回填（2027-01-02，第 15 周封版）

| 任务 | Issue | 状态 | 说明 |
| --- | --- | --- | --- |
| T13 | #109 | Done（PR #111） | 迁移执行记录与回滚验证已合并 |
| T14 | #110 | Done（PR #112） | qbank 内部端口四端口 + 16 个单测已合并 |
| T15–T16 | 待建 | Backlog（未开始） | 快照一致性校验、发布考试；未实现 |
| T17–T19 | 待建 | Backlog（未开始） | 进入考试、手动交卷、自动交卷；未实现 |
| T20–T24 | 待建 | Backlog（未开始） | AI 初评、降级、复核、发布成绩、查分；未实现 |

> 本表为第 15 周封版状态回填；T15–T24 未实现，已在 `docs/review/project-freeze.md` 封版范围说明中登记，不冒充通过。MVP1 未实现的 T4–T12 对应 Issue #41（已关闭）与 #43–#50（标注 `deferred`）。

## 3. 依赖与关键路径

```text
T13 ─┬─ T14 ─┬─ T16 → T17 → T18 ─┬─ T19
     │       │                    └─ T20 → T21 → T22 → T23 → T24
     └─ T15 ─┘
```

- 关键路径：`T13 → T14/T15 → T16 → T17 → T18 → T20 → T21 → T22 → T23 → T24`。
- `T14`（内部接口）与 `T15`（快照校验）在 `T13` 后可并行；`T19`（自动交卷）在 `T18` 后可与 grading 线并行。
- 跨模块闸门：`T16` 依赖 `T14` 的 qbank 受控命令；`T20` 依赖 `T18` 提供 `SUBMITTED` 样本与 `T13` 迁移完成。

## 4. 第 12 周资产回写映射

| 资产 | 回写位置 | 说明 |
| --- | --- | --- |
| 5 条 spec 坏点 | `spec/mvp2-scope.md` §3~§5 | #1（AC-10/11 可测性）→ AC-E4；#3（AC-5 自动交卷触发）→ AC-E4；#5（DDL 归属）→ T13 迁移计划 M-1；#2/#4 已在 `contract-v0.3` 冻结，仅登记（AC-G4/G2） |
| 7 条 AI 幻觉 | `CLAUDE.md`「AI 幻觉黑名单」 | AI-01~07 逐条落地；AI-08 追溯检查由组长随本 docs PR 集成，合并后更新覆盖数，保留 12-09 0/7 历史 |
| 补丁 #1–#7 | `docs/review/mvp2-task-boundaries.md` 与 `plans/mvp2-plan.md` | #1（T5–T7 未验证）→ T16~T19 验收；#2/#5 → AC-G1~G5 证据；#3 → T14；#4 → AC-E4；#7 → CLAUDE.md 黑名单 |

## 5. 看板与分支回填

- 看板（Project #2）：按本表创建 T13–T24 的 Issue 并录入 `Iteration=第13周` 起、`Priority`、`Due date`、`Assignees`；`Dependency reference` 填上游任务；`Review assignment` 按模块评审人填写。
- 分支：见 `plans/branch-plan.md` §6；Issue 创建后把 `<待建>` 回填为实际 Issue 编号，分支名不改变任务边界。
- 评审：每任务至少 1 名非作者模块 owner 评审；跨模块契约/接口（T13、T14、T16）须集成负责人李昕彤评审。

## 6. 状态与待确认

- 本文件为第 13 周汇总稿，随 Issue #106 唯一 docs PR 提交；不包含业务代码实现。
- T13 迁移执行前需完成 `docs/architecture/mvp2-migration-plan.md` 评审与备份留证；迁移未评审通过不得启动 T14 起的业务开发。
- MVP2 任务 Issue 编号待建；回填后更新本表与 `plans/branch-plan.md`。

## 7. 变更记录

| 版本 | 日期 | 变更人 | 变更内容 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-23 | 李昕彤 | 汇总 T13–T24 共 12 个任务；绑定 AC-B1~B3、AC-E1~E4、AC-G1~G5；补人工边界、依赖、第 12 周资产回写与看板/分支回填说明 |
