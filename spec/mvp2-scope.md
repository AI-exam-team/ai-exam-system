# MVP2 范围与增量 AC（mvp2-scope）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.2（第 14 周增量） |
| 状态 | 待评审（v0.1 已合并；v0.2 仅增量登记候选错误码） |
| 日期 | 2026-12-29 |
| 负责人 | 李昕彤（组长 / 集成与契约） |
| 依据 | `spec/module-01~03`、`spec/contract-v0.3.md`、`spec/openapi.yaml`、`docs/architecture.md` §5.1/§6.3/§6.5、`adr/ADR-001~005`、`docs/database/schema.sql`、`docs/acceptance/mvp1-patch-list.md`、`docs/acceptance/spec-badpoints.md`、Issue #106 各模块定稿评论 |
| 范围 | MVP2 启动周只做需求与验收标准，**不写业务代码**；AC 均指 MVP2 相对 MVP1 的增量 |

---

## 1. 三条候选能力

| 能力 | 覆盖模块 | 对应任务 | 对应 AC |
| --- | --- | --- | --- |
| ① 试卷组卷与发布 | qbank（组卷/快照/内部接口）+ exam（发布） | T13–T16 | AC-B1~B3、AC-E1 |
| ② 在线作答与交卷 | exam（进入、手动交卷、自动交卷与幂等） | T17–T19 | AC-E2~E4 |
| ③ AI 阅卷、复核与本人查分 | grading（初评、校验降级、复核、发布、查分） | T20–T24 | AC-G1~G5 |

> 不在 MVP2 范围：客观题与自动判分、管理员、自助注册、密码找回、支付、排名、监考、AI 出题/错题讲解/自动定分、多租户、移动端、第二家模型接入。

## 2. 编号与模板约定

- 统一模板：附录 A（AC 条目）+ 附录 B（任务表）。
- AC 编号：`AC-模块缩写-序号`，如 `AC-B1`（qbank）、`AC-E1`（exam）、`AC-G1`（grading）。
- 任务编号：从 `T13` 起；迁移任务 `T13` 单独前置，`T14` 起承接业务任务。
- 九列需求 ID：`MVP2-模块-序号`；grading 的 T8–T12 回填为 `MVP2-GRADING-03~07`（01/02 已被第 12 周两条已冻结坏点占用，仅登记）；AI 禁止项沿用 `AI-01~08`。
- 错误码只写已登记项；新增候选错误码必须标注「候选，待契约 v0.4 登记」，不得冒充已生效。
- 旧 AC 均指 `spec/module-01~03` 的 MVP1 AC；`module-01 AC-4`、`module-02 AC-1~AC-11`、`contract-v0.3` grading 全部为受保护旧 AC。

---

## 3. 能力① 试卷组卷与发布（T13–T16）

> qbank 侧：AC-B1~B3（周裔主笔，孙宇萱复核）；exam 发布侧：AC-E1（钱斓轩主笔，李昕彤复核签字）。

### 3.1 qbank 增量 AC

| AC 编号 | 优先级 | 来源 | 数据变更 | 与 MVP1 交互 | 状态流转 | AC 描述 | 异常流 | 幂等键 | 证据方式 | 人工边界 | 本周是否实现 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| AC-B1 组卷快照一致性校验 | P1 | 补丁 #1（T3/T4 未验证）、补丁 #3；ADR-001；架构 R-01（组卷快照事务原子性） | 复用 `papers` / `paper_items`；新增 `paper_items` 快照完整性校验，不改表结构 | 读 `questions`（`ACTIVE`）、写 `paper_items` 快照；不破坏 `module-01 AC-4`（总分=各题分值之和、单题分值继承不可改） | 无新增状态；`papers.status` 仍为 `DRAFT`（发布归 exam） | 教师以 2–5 道 `ACTIVE` 题目组卷保存后，`paper_items` 每行 5 个快照列（`type_snapshot`、`stem_snapshot`、`reference_answer_snapshot`、`rubric_json_snapshot`、`total_score_snapshot`）与组卷时题目原值逐字段一致，且原有 `score` 列等于题目原分值、`papers.total_score = Σ paper_items.score`；数据库查询可验证 | 任一行快照字段与原题不一致 → 组卷事务回滚，返回 409 `PAPER_SNAPSHOT_INCONSISTENT`（候选，待契约 v0.4 登记），不落任何 `paper_items` 记录 | 无（非定时/重试类） | ① `SELECT paper_items` 逐一列出 5 个快照列与 `questions` 原值逐字段对比，全部一致；② 核对 `score` 列 = 题目原分值，且 `papers.total_score = Σ paper_items.score`；③ `curl` 保存试卷接口返回体 + 事务回滚后 `paper_items` 行数不变（无半成品） | 迁移 + 状态机（快照冻结） | 否 |
| AC-B2 已发布试卷题目被改的隔离（快照冻结） | P1 | `adr/ADR-001-qbank-snapshot.md`（C-01 组卷引用题目还是保存快照） | 无表结构变更；约束「`paper_items` 快照一经生成即不可被 `questions` 后续改动回溯」 | `paper_items` 为 `questions` 的快照，与后续编辑解耦；不破坏 `module-01 AC-4` 及 exam 已发布试卷读取 | 无（只约束数据一致性） | 教师修改某道已组卷题目（题干/参考答案/评分点）后，已存在试卷的 `paper_items` 快照字段保持不变；再次组卷才生成新快照；数据库查询可验证历史试卷快照未被污染 | 历史快照被越权写 / 外部 SQL 篡改 → 读取校验发现不一致 → 返回 409 `PAPER_SNAPSHOT_MUTATED`（候选，待契约 v0.4 登记），禁止继续发布 | 无 | ① 教师修改某道已组卷题目后，`SELECT` 对比旧试卷 `paper_items` 5 个快照列的 `HEX()` 值前后一致，无追溯改写；② 构造可观测场景：对历史快照注入越权写 / 外部 SQL 篡改 → 读取校验发现不一致 → 返回 409 `PAPER_SNAPSHOT_MUTATED`（候选），禁止继续发布 | 迁移 + 状态机 | 否 |
| AC-B3 qbank 内部接口签名冻结 | P1 | 补丁 #3（`markPublished` / 快照查询未冻结） | 无表结构变更；冻结 qbank 对 exam 暴露的内部接口签名 | exam（T16 发布）依赖 qbank `markPublished` / `markClosed` / `findDuePapers` / 快照查询；不破坏 MVP1 交接契约（仅 `DRAFT` 试卷可交接） | `papers.status` 由 exam 调用后 `DRAFT → PUBLISHED`；到期后 `PUBLISHED → CLOSED`（qbank 只提供接口） | 三方（qbank 周裔 / exam 钱斓轩 / 集成李昕彤）确认**同一签名表**（参数 / 返回 / 错误码）并写入 `spec/mvp2-scope.md`；T16 按此实现 | 对非 `DRAFT` 试卷调 `markPublished` → 409 `PAPER_NOT_DRAFT`（待契约升版转正式）；`getPaperSnapshot` 查询不存在的 `paperId` → 404 `PAPER_NOT_FOUND` | `markPublished` 非幂等：条件更新 `WHERE status='DRAFT'` 影响 0 行即返回 409 `PAPER_NOT_DRAFT`（ADR-004 §1）；`markClosed` 对 `CLOSED` 幂等成功 | ① 三方对 `markPublished(paperId, teacherId, startAt, endAt, publishedAt)`、`markClosed(paperId)`、`findDuePapers(now)`、`getPaperSnapshot(paperId)` 的**签名表**逐条签字，Issue 评论留证；② `spec/mvp2-scope.md` 签名表冻结 + 文档 diff（qbank 内部接口为进程内端口，不写 `openapi.yaml`）；③ 验 `markPublished`：对非 `DRAFT` 调用影响 0 行返回 409 `PAPER_NOT_DRAFT` | 迁移 + 状态机 | 否 |

**AC-B3 签名表（冻结基线，待三方逐条签字）**

| 接口 | 参数 | 返回 | 主要错误码 | 说明 |
| --- | --- | --- | --- | --- |
| `PaperLifecyclePort.markPublished` | `paperId, teacherId, startAt, endAt, publishedAt` | `PaperForExam` | 404 `PAPER_NOT_FOUND`、403 `FORBIDDEN`、409 `PAPER_NOT_DRAFT` / `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` | qbank 受控写命令；exam 不直接写 `papers` |
| `PaperLifecyclePort.markClosed` | `paperId` | `void` | 404 `PAPER_NOT_FOUND`、409 `PAPER_NOT_PUBLISHED`（候选，待契约 v0.4 登记）；已 `CLOSED` 幂等成功 | 到期全部答卷交卷成功后调用 |
| `PaperDueQueryPort.findDuePapers` | `now` | `[{ paperId, endAt }]` | — | 只读；枚举 `PUBLISHED && endAt <= now`（含零答卷） |
| `PaperQueryPort.getPaperSnapshot` | `paperId` | `PaperForExam`（冻结快照） | 404 `PAPER_NOT_FOUND` | 只读；不回源 `questions` |

### 3.2 AC-E1 发布考试（T5 / T16）

| 字段 | 内容 |
| --- | --- |
| AC 编号 / 优先级 | `AC-E1` · P1 |
| 能力 / 来源 | ① 试卷组卷与发布；第 12 周 T5；补丁 #1（T5–T7 未验证 AC）、补丁 #3（`markPublished` 签名冻结）；与 5 条坏点无直接对应 |
| 数据变更 | **exam 侧无数据变更**（MVP1「一份试卷即一场考试」，无 exam 自有考试记录表，ADR-004 备选 C 已否决）。仅经 `PaperLifecyclePort.markPublished(paperId, teacherId, startAt, endAt, publishedAt)` 改 qbank `papers`：`status / start_at / end_at / published_at`；exam 不直接写表 |
| 与 MVP1 交互 | `teacherId` 只取 JWT subject（复用 T2 鉴权），不接受请求体传入；读 T4 组卷 DRAFT 快照（PR #87 未合并，按「待冻结」标注）；不破坏 `module-01 AC-1~AC-4`（重点 AC-4）、`module-02 AC-1~AC-11` |
| 状态流转 | paper：`DRAFT → PUBLISHED` |
| AC 描述 | `POST /api/v1/papers/{paperId}/publish`，请求体 `startAt`、`endAt` 必填（ISO-8601 带时区），`publishedAt` 取服务端时间、不接受请求传入。成功返回 `200 Paper`（`id/title/items[{questionId,order,score}]/totalScore/status/startAt/endAt/publishedAt/createdBy`），`status=PUBLISHED`，窗口字段非空；`PaperForExam` 仅为 qbank 进程内 DTO，不是 HTTP 响应体 |
| 异常流 | ① 缺 `startAt/endAt` 或格式非法 → 400 `VALIDATION_ERROR`；② 未认证 → 401 `UNAUTHORIZED`；③ 试卷不存在 → 404 `PAPER_NOT_FOUND`；④ `createdBy != teacherId` 或角色非教师 → 403 `FORBIDDEN`；⑤ 非 `DRAFT`（含重复发布）→ 409 `PAPER_NOT_DRAFT`；⑥ `items` 为空 → 409 `EMPTY_PAPER`；⑦ `totalScore` 与分值汇总不符 → 409 `PAPER_SCORE_MISMATCH`；⑧ `startAt >= endAt` 或发布时 `endAt` 已过期 → 409 `INVALID_EXAM_WINDOW`。失败后试卷保持 `DRAFT`，窗口字段不写入 |
| 幂等键 | 不适用（非定时/重试类）。`markPublished` 不是幂等成功命令：重复发布返回 409 `PAPER_NOT_DRAFT`（与 `CLOSED` 幂等的 `markClosed` 不同） |
| 证据方式 | curl `POST /api/v1/papers/{paperId}/publish` 输出；DB 查 `papers.status/start_at/end_at/published_at`；异常用例覆盖 400/401/403/404/409 各分支；文档链接 PR #90 §4.1 |
| 人工边界 | 状态机 |
| 本周是否实现 | 否 |

---

## 4. 能力② 在线作答与交卷（T17–T19）

> exam 侧 AC-E2~E4（钱斓轩主笔，李昕彤复核签字）。接口端点按 `docs/architecture.md` §6.3。

### 4.1 AC-E2 进入考试（T6 / T17）

| 字段 | 内容 |
| --- | --- |
| AC 编号 / 优先级 | `AC-E2` · P1 |
| 能力 / 来源 | ② 在线作答与交卷；第 12 周 T6；补丁 #1 |
| 数据变更 | 接口①只读、无数据变更；接口②创建本人答卷：`answer_sheets`（`id, paper_id, student_id, status='DRAFT', started_at, submitted_at NULL, submit_type NULL, version=0`）；唯一约束 `uk_answer_sheet_paper_student(paper_id, student_id)` |
| 与 MVP1 交互 | 只读 qbank 试卷冻结快照，只 import `com.aiexam.modules.qbank.api`，不得 import qbank domain 或直接访问 Mapper/表；学生 JWT 鉴权复用 T2；不破坏 `module-01 AC-4`、`module-02 AC-2/AC-3/AC-7/AC-9` |
| 状态流转 | 试卷状态不变；答卷：`DRAFT`（首次进入时创建） |
| AC 描述 | **接口①** `GET /api/v1/exams/{paperId}`：只读返回 `ExamDetail`（含 `serverTime`，`answerSheetId`/`answerSheetStatus` 可为 `null`，不创建答卷；含题目与分值，不含参考答案与评分点）。**接口②** `POST /api/v1/exams/{paperId}/answer-sheet`：创建或返回本人答卷，首次 201、已有 200（不新建）。「可保存并恢复草稿」不属本 AC：保存走 `PUT /api/v1/answer-sheets/{id}/answers`（按题覆盖，`savedAt` 服务端时间，落 `answer_items`），进入页只按 `answerSheetId` 读取 |
| 异常流 | ① 未认证 → 401 `UNAUTHORIZED`；② 非学生角色 → 403 `FORBIDDEN`；③ 试卷不存在或不是 `PUBLISHED`（含 `DRAFT`、`CLOSED`）→ 404 `PAPER_NOT_FOUND`（不泄露存在性）；④ `PUBLISHED` 且 now < `startAt` → 403 `EXAM_NOT_STARTED`；⑤ `PUBLISHED` 且 now ≥ `endAt` → 403 `EXAM_CLOSED`；⑥ 越权访问他人答卷 → 403 `FORBIDDEN`；⑦ 答卷不存在（答卷类接口）→ 404 `ANSWER_SHEET_NOT_FOUND` |
| 幂等键 | 接口②靠唯一约束 `uk_answer_sheet_paper_student(paper_id, student_id)` 保证一人一卷：并发创建一方成功、另一方重读返回已有答卷 200（ADR-002） |
| 证据方式 | curl `GET /api/v1/exams/{paperId}` 与 `POST /api/v1/exams/{paperId}/answer-sheet`，覆盖试卷状态（DRAFT/PUBLISHED/CLOSED/不存在）与窗口（未开始/窗口内/已结束）组合；DB 查 `answer_sheets` 字段与唯一约束 |
| 人工边界 | 状态机 + 并发（首次进入唯一约束） |
| 本周是否实现 | 否 |

### 4.2 AC-E3 交卷（T7 / T18）

| 字段 | 内容 |
| --- | --- |
| AC 编号 / 优先级 | `AC-E3` · P1 |
| 能力 / 来源 | ② 在线作答与交卷；第 12 周 T7；补丁 #1；`module-02 AC-4/AC-6/AC-7/AC-11`；ADR-002 |
| 数据变更 | 同一事务内按题 upsert `answer_items`（`saved_at = submitted_at`）+ 条件更新 `answer_sheets`（`status='SUBMITTED'`、`submitted_at` 服务端时间、`submit_type='MANUAL'`、`version=version+1 WHERE id=? AND status='DRAFT'`）；无「答案快照」新表/新字段 |
| 与 MVP1 交互 | 交卷结果供 grading 只读消费（仅 `SUBMITTED`）；不改 qbank 试卷状态；不破坏 `module-02 AC-4/AC-6/AC-7/AC-11`、`module-03 AC-1` |
| 状态流转 | 答卷：`DRAFT → SUBMITTED`（只允许一次） |
| AC 描述 | `POST /api/v1/answer-sheets/{id}/submit`，请求体必须携带全量 `answers`、覆盖本试卷全部题目，未作答题传 `content:""`（architecture §6.3.6）。成功返回 200，答卷状态 `SUBMITTED`，`submitType=MANUAL`，`submittedAt` 为服务端时间。**未作答题以空答案保存，最终得分由 grading 复核确定**（`contract-v0.3` §3：空答案允许请求 AI，AI 返回 0 仍须教师确认，不得在 exam 侧宣称计 0 分或自动视为已评） |
| 异常流 | ① 缺题/多题/重复/超长 → 400 `VALIDATION_ERROR`，事务回滚保持 `DRAFT`；② 未认证 → 401 `UNAUTHORIZED`；③ 非本人答卷 → 403 `FORBIDDEN`；④ 答卷不存在 → 404 `ANSWER_SHEET_NOT_FOUND`；⑤ 重复提交（双击/网络重试/自动交卷先完成/兜底刚完成）→ 409 `EXAM_ALREADY_SUBMITTED`，答案、`submittedAt`、`submitType` 不变；⑥ 窗口外：now < `startAt` → 403 `EXAM_NOT_STARTED`；now ≥ `endAt` → 先执行兜底条件更新，成功 → 409 `EXAM_ALREADY_SUBMITTED`，仍为 `DRAFT` → 403 `EXAM_CLOSED`（architecture §6.3.6 检查顺序） |
| 幂等键 | `uk_answer_sheet_paper_student(paper_id, student_id)` 唯一约束 + 条件更新 `WHERE status='DRAFT'`（ADR-002）；不引入 `submissionId` |
| 证据方式 | curl `POST /api/v1/answer-sheets/{id}/submit`；DB 查 `answer_sheets.status/submitted_at/submit_type/version` 与 `answer_items` 全量答案；重复/并发/回滚用例（参考 ADR-002 §6 并发矩阵） |
| 人工边界 | 并发 + 状态机 |
| 本周是否实现 | 否 |

### 4.3 AC-E4 到点自动交卷与幂等（T7 / T19）

| 字段 | 内容 |
| --- | --- |
| AC 编号 / 优先级 | `AC-E4` · P1 |
| 能力 / 来源 | ② 在线作答与交卷；第 12 周 T7；坏点 #1（AC-10/11 可测性）、坏点 #3（AC-5 自动交卷触发方式）；补丁 #1、补丁 #4；ADR-002、ADR-004 |
| 数据变更 | 到期试卷全部 `DRAFT` 答卷条件更新：`status='SUBMITTED'`、`submit_type='AUTO'`、`submitted_at = papers.end_at`（不是扫描时刻）、`version=version+1 WHERE status='DRAFT'`；以最后一次成功保存的答案为准（不重写答案）；全部交卷成功后经 `markClosed` 改 qbank `papers.status → CLOSED`，exam 不直接写表 |
| 与 MVP1 交互 | 仅通过 `com.aiexam.modules.qbank.api` 调用 `findDuePapers` / `markClosed`；不直接访问 qbank Mapper/表；不破坏 `module-01 AC-4`、`module-02 AC-5`、`module-03 AC-9`（发布成绩依赖 `CLOSED`） |
| 状态流转 | paper：`PUBLISHED → CLOSED`；答卷：`DRAFT → SUBMITTED` |
| AC 描述 | 单实例 `@Scheduled(fixedDelay=30_000)`（非 `fixedRate`）、单批上限 200，`findDuePapers(now)` 扫描 `status=PUBLISHED && endAt <= now` 的试卷（含零答卷试卷）；逐份自动交卷，该试卷全部答卷交卷成功后才 `markClosed`。**请求兜底**：`endAt` 后学生调保存/交卷时，先对本人 `DRAFT` 答卷执行同一条件更新；兜底成功 → 409 `EXAM_ALREADY_SUBMITTED`，仍 `DRAFT` → 403 `EXAM_CLOSED`；进入接口仍 403，状态由 `GET /api/v1/exams?status=AVAILABLE` 的 `answerSheetStatus` 展示 |
| 异常流 | ① 单份试卷处理异常（含状态已非 `PUBLISHED`）→ 按试卷 try/catch 记日志并继续处理其他试卷，下一轮重试；不新造未登记错误码（`PAPER_NOT_PUBLISHED` 已按候选登记，见 AC-B3 签名表；可按候选口径使用，转正式须待契约 v0.4 登记）；② 任一份答卷交卷失败 → 本轮不 `markClosed`，下一轮重试；③ 试卷不存在 → 记日志跳过；④ 重复扫描 → 幂等，无副作用；⑤ 失败重试：不设硬性次数上限、不加补偿表，按 30s `fixedDelay` 下一轮自然重试，单份失败记日志、不阻塞其他答卷，连续失败升级人工（architecture §6.3.8）；告警阈值/方式在 T19 实现任务细化，不写进 AC 数值 |
| 幂等键 | `uk_answer_sheet_paper_student` 唯一约束 + `WHERE status='DRAFT'` 条件更新 + `markClosed` 对 `CLOSED` 天然幂等（无 `scanId`：schema 无此字段，MVP1 单实例 `fixedDelay` 不重叠；多实例需另起 ADR） |
| 证据方式 | 调度器测试覆盖到期试卷 + 零答卷 + 单份失败隔离；连续跑两轮对比无副作用；DB 断言 `submitted_at = end_at`、`submit_type='AUTO'`；兜底路径用例（`endAt` 后保存/交卷 → 409/403） |
| 人工边界 | 定时幂等 + 并发 + 状态机 |
| 本周是否实现 | 否 |

---

## 5. 能力③ AI 阅卷、复核与本人查分（T20–T24）

> grading 侧 AC-G1~G5（王麒博主笔，左恩东复核；证据方式由孙宇萱补强）。依据 `spec/module-03-grading.md`、`spec/contract-v0.3.md` §1–5、`spec/openapi.yaml`、`docs/database/schema.sql`。前置：T13 迁移与回滚评审通过、T18 提供已交样本。沿用现有表，无新增列，不回写 exam 状态。K = `(answer_sheet_id, question_id)`，R = `grade_results`，P = `grade_publications`。

| AC 编号 | 优先级 | 来源 | 数据变更 | 与 MVP1 交互 | 状态流转 | AC 描述 | 异常流 | 幂等键 | 证据方式 | 人工边界 | 本周是否实现 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| AC-G1 已交卷逐题初评 | P1 | MVP2-GRADING-03（T8 #46，补丁 2） | R 写 `ai_status`、`rubric_hits`、`ai_reason`、`ai_score` | 读 `answer_sheets`、`answer_items` 和卷内评分点；保 `module-03 AC-1~3/13` | `NOT_STARTED → PENDING → SUCCEEDED` | SUBMITTED 样本 6+4 只中首点，同步 200，逐点有理由，建议 6，确认 NULL，重发返回原 ID | 草稿 409 `ANSWER_NOT_SUBMITTED`，不写库；并发 409 `AI_GRADING_IN_PROGRESS`，均不增调用 | K（`(answer_sheet_id, question_id)`） | ① 用替身模型，POST `ai-grade` 成功后重放同 K：模型桩累计调用 =1、R 表 K 仅 1 行；② DB 查 R 行核对 `ai_status=SUCCEEDED`、`ai_score=6`、`rubric_hits` 两项逐点有 reason、`reviewed_score IS NULL`；③ 用 DRAFT 答卷触发验 409 `ANSWER_NOT_SUBMITTED` 且 R 不新增行；④ 并发重复触发验 409 `AI_GRADING_IN_PROGRESS` 且模型调用数不增 | 并发 + 状态机 | 否 |
| AC-G2 AI 输出校验与失败降级 | P1 | MVP2-GRADING-04（T9 #47，GRADING-02，坏点 4） | R 写 `attempt_count`、`current_attempt`、`last_error_code` 及脱敏审计 | 沿用评分点 ID 与分值；保 `module-03 AC-4/5` | `PENDING → FAILED`，余量内可重试 | 合法输出 200；仅可重试网络故障每请求最多重试 1 次，单次超时 30s，每 K 最多 3 次实际调用 | 越界兼合计错优先 502 `AI_SCORE_OUT_OF_RANGE`；缺点或合计错 502 `AI_OUTPUT_INVALID`；超时/其他上游失败 502 `AI_SERVICE_TIMEOUT` / `AI_SERVICE_UNAVAILABLE`。整题无建议分，保留确认分，耗尽再调 409 `AI_ATTEMPT_LIMIT_REACHED` | K 计额度，K + `current_attempt` 防旧响应 | ① 分别注入坏 JSON / 字段越界 / 超时响应：核对 502 `AI_OUTPUT_INVALID` / `AI_SCORE_OUT_OF_RANGE` / `AI_SERVICE_TIMEOUT`；② 核对 R 表 `attempt_count` 逐次递增、`current_attempt` 更新、`last_error_code` 落库；③ 连调至第 4 次验 409 `AI_ATTEMPT_LIMIT_REACHED` 且不再增调用；④ FAILED 后人工 PUT 复核保存 `reviewed_score`，验 200 且 `ai_score`/`ai_reason` 原值不变 | 并发 + 状态机 | 否 |
| AC-G3 教师复核与迟到保护 | P1 | MVP2-GRADING-05（T10 #48，G-05） | R 更新 `reviewed_score`、`reviewed_by`、`reviewed_at`、`review_comment` | 读取试卷归属和已交状态；保 `module-03 AC-6~8/13` | 未确认 → 已确认，可更新；抢先复核使 `PENDING → FAILED` | 所属教师发布前可在四种 AI 状态下 PUT 复核，满分 10 时先 0 后 10 均 200，保留最新人、服务端时间及意见，AI 原值不动 | −1、11、1.5、null 均 400 `INVALID_REVIEWED_SCORE`，原值不变；迟到 409 `AI_RESULT_DISCARDED` | K 更新当前行，AI 写回须匹配当前尝试且 `reviewed_score IS NULL` | ① 同一题连续两次 PUT 复核（7→8）：验只保留最新 `reviewed_score=8`、`reviewed_by`、`reviewed_at`、`review_comment`，`ai_score` 仍为 6；② 分别提交 −1/11/1.5/null 验 400 `INVALID_REVIEWED_SCORE` 且原值不变；③ 阻塞模型 → 先复核 → 释放 AI 响应：验 409 `AI_RESULT_DISCARDED` 且不覆盖确认分，对比复核字段与 AI 原值快照 | 并发 + 状态机 | 否 |
| AC-G4 整场复核校验与统一发布 | P1 | MVP2-GRADING-06（T11 #49，GRADING-01，坏点 2） | P 写唯一 `paper_id`、`published_at`、`published_by`，不存总分 | 读 `papers`、全部已交卷及逐题确认；保 `module-03 AC-9/10/13/14` | 推导 READY → PUBLISHED，卷仍 CLOSED | 空答即使 AI 给 0 仍待复核，人工确认 0 后待复核 1→0。两卷 (7,8)/(0,10) 汇总 15/10，发布及重发 200，原时间不变 | 未关卷、无已交卷、缺确认分别 409 `PAPER_NOT_CLOSED` / `NO_SUBMITTED_ANSWER_SHEETS` / `GRADE_NOT_FULLY_REVIEWED`，P 无记录。发布后初评或复核 409 `GRADES_ALREADY_PUBLISHED`，成绩锁定 | `paper_id` | ① 插入 P 后提交前注入事务异常：回滚后独立连接查 P 0 行，S1/S2 均不可见；② 发布 + 重发验 200 且 P 仅 1 行、`published_at` 不变；③ DB 核对两卷 finalScore 汇总 =15 / 10（由逐题 `reviewed_score` 汇总，非 `ai_score`） | 状态机 + 并发（事务原子） | 否 |
| AC-G5 学生本人查分与访问隔离 | P1 | MVP2-GRADING-07（T12 #50，补丁 2/5） | 只读 P、R 和答卷，不落 `finalScore` | 沿用 JWT 身份及答卷归属；保 `module-03 AC-11/12` | 未发布不可见 → 发布后本人可见 | `GET /api/v1/my/grades/{paperId}`（**路径待冻结**，以契约 v0.4 为准；当前参考 `openapi.yaml`），同卷 S1/S2 各 200，仅见本人确认分、意见和总分 15/10，不含 AI 分、理由、评分点、参考答案或审计字段 | 发布前 403 `SCORE_NOT_PUBLISHED`；失效凭证 401 `UNAUTHORIZED`，均无成绩。非所属教师复核 403 `FORBIDDEN`，不改库 | 只读，按登录人和 `paperId` 隔离 | ① 同卷 S1/S2 各切 JWT 请求 `GET /api/v1/my/grades/{paperId}`：两份响应各 200，仅见本人 `reviewed_score`/`review_comment`/总分，逐字段对照确认不含 `ai_score`、`ai_reason`、`rubric_hits`、参考答案、评分点及审计字段；② 不虚构 `studentId` 参数，身份仅取 JWT；③ 发布前验 403 `SCORE_NOT_PUBLISHED`、失效 JWT 验 401 `UNAUTHORIZED`、教师越权验 403 `FORBIDDEN` 且不改库 | 状态机 + 越权隔离 | 否 |

> 人工复核边界：AC-G1/G3/G4 联测旧 AC-13，人工检查同题并发、迟到条件更新、复核与发布互斥及事务回滚。自动交卷与扫描幂等由 exam 负责，grading 只消费提交结果。补丁 #2/#5 的证据按 AC 留存版本、脱敏请求响应、DB 前后值及模型计数。

---

## 6. 异常流与错误码汇总

| 场景 | HTTP | 错误码 | 状态 | 对应 AC |
| --- | --- | --- | --- | --- |
| 组卷快照与原题不一致 | 409 | `PAPER_SNAPSHOT_INCONSISTENT` | 候选，待契约 v0.4 登记 | AC-B1 |
| 历史快照被篡改 | 409 | `PAPER_SNAPSHOT_MUTATED` | 候选，待契约 v0.4 登记 | AC-B2 |
| 发布非 `DRAFT` / 重复发布 | 409 | `PAPER_NOT_DRAFT` | 待契约升版转正式 | AC-B3、AC-E1 |
| 发布空卷 / 总分不符 / 窗口非法 | 409 | `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` | 已登记（contract） | AC-E1 |
| qbank 内部端口 `markClosed` 关闭非 `PUBLISHED` 试卷 | 409 | `PAPER_NOT_PUBLISHED` | 候选，待契约 v0.4 登记 | AC-B3 |
| 试卷不存在 / 非 `PUBLISHED` | 404 | `PAPER_NOT_FOUND` | 待契约升版 | AC-B3、AC-E1、AC-E2 |
| 窗口未开始 / 已结束 | 403 | `EXAM_NOT_STARTED` / `EXAM_CLOSED` | 已登记（contract） | AC-E2、AC-E3、AC-E4 |
| 重复交卷 / 已交卷保存 | 409 | `EXAM_ALREADY_SUBMITTED` | 已登记（contract） | AC-E3、AC-E4 |
| 答卷不存在 | 404 | `ANSWER_SHEET_NOT_FOUND` | 已登记（contract） | AC-E2、AC-E3 |
| 参数校验失败 | 400 | `VALIDATION_ERROR` | 待契约升版 | AC-E1、AC-E3 |
| 未认证 / 越权 | 401 / 403 | `UNAUTHORIZED` / `FORBIDDEN` | 已登记（contract） | AC-E1~E3、AC-G5 |
| grading 初评 / 复核 / 发布 / 查分 | 400/403/409/502 | 按 `contract-v0.3` §6 | 已冻结 | AC-G1~G5 |

> 注：exam 对外接口对「试卷不存在 / 非 `PUBLISHED`」仍按 AC-E2 返回 404 `PAPER_NOT_FOUND`，与内部端口 `markClosed` 的 409 `PAPER_NOT_PUBLISHED` 分属不同场景。

## 7. 与 MVP1 交互及受保护旧 AC

- **qbank**：`paper_items` 快照为 exam/grading 的唯一题目来源；不破坏 `module-01 AC-1~AC-4`（重点 AC-4：DRAFT 保存、总分=各题分值之和、单题分值继承不可改、不设 `startAt/endAt`）。
- **exam**：发布/关闭经 qbank 受控命令（ADR-004），不直接写 `papers`；交卷后答卷只读；不破坏 `module-02 AC-1~AC-11`。
- **grading**：只消费 `SUBMITTED` 答卷；不破坏 `contract-v0.3` 已冻结的初评、复核、发布、查分规则及 `module-03 AC-1~AC-14`。
- **鉴权**：教师/学生身份均取自 JWT，不接受请求体传入 `teacherId`/`studentId`（复用 T2）。

## 8. 第 12 周九列需求回填

### 8.1 grading T8–T12

| 需求 ID | 来源 | 模块 | 需求描述 | 验收标准 | 证据方式 | 优先级 | 本周是否实现 | 状态 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| MVP2-GRADING-03 | T8 #46，补丁 2 | grading | 已交卷逐题初评 | G1 仅调用一次且复用同一结果 | 请求对照、模型计数、DB | P1 | 否 | 定稿 |
| MVP2-GRADING-04 | T9 #47，GRADING-02 | grading | 整题校验与降级 | G2 非法结果整题拒绝，失败可人工处理 | 故障样本、审计行 | P1 | 否 | 定稿 |
| MVP2-GRADING-05 | T10 #48，G-05 | grading | 教师复核与迟到保护 | G3 最新确认生效，AI 原值不变 | 两次 PUT、并发前后快照 | P1 | 否 | 定稿 |
| MVP2-GRADING-06 | T11 #49，GRADING-01 | grading | 整场原子发布 | G4 空答须确认，失败全不可见，重发时间不变 | 事务注错、双账号查分 | P1 | 否 | 定稿 |
| MVP2-GRADING-07 | T12 #50，补丁 2/5 | grading | 本人查分隔离 | G5 两人各见本人结果，无内部字段 | 脱敏响应、字段对照 | P1 | 否 | 定稿 |

### 8.2 AI 幻觉转需求（AI-01~08）

| 条目 | 补充验收标准 | 补充证据方式 |
| --- | --- | --- |
| AI-01 核对 JAR 类名 | 引用类名前有「类查找结果」记录，且构建成功 | 类查找命令输出截图 + 成功构建日志摘要 |
| AI-02 JDBC 双配置验证 | 默认配置下 AuthIT 通过；dev/demo 能连接 MySQL | 测试摘要（含通过数）+ 脱敏连接日志 |
| AI-03 utf8mb4 排序规则 | 全新库执行 `schema.sql` 两次无 3780 错误 | 库/表/关联列 `SHOW CREATE` 输出 + 执行记录 |
| AI-04 中文种子脚本 | 两 seed 经标准输入导入后中文与源文一致；样本 = 2 题 / 4 评分点 / 1 卷 / 2 试卷题 | seed 导入前后文本 diff（一致）+ 计数查询结果 |
| AI-05 Windows 安装参数 | 使用前核对对应版本支持情况，命令成功且服务可用 | 版本与参数来源说明 + 退出码 + 服务可用性检查结果 |
| AI-06 gh 可用性核对 | gh 缺失时改用授权网页/API，两种情形均能核对仓库与 PR 编号 | `gh --version`/账号输出 或 网页/API 截图（脱敏） |
| AI-07 Maven/JDK 版本 | 本地与 CI 版本核对一致；无 Maven 时定位可用安装或报告缺失 | 目录/版本/命令/测试数/结果/执行环境记录 |
| AI-08 7/7 规则核对 | 以合并提交逐条核对 7 条规则并附段落与结论，更新幻觉清单 | 段落对照表 + 复查结论 + 更新后的幻觉清单 |

> 共性标准：全部证据须脱敏、可追溯、可由非作者复核。

## 9. 变更记录

| 版本 | 日期 | 变更人 | 变更内容 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-23 | 李昕彤 | 汇总 Issue #106 各模块定稿：3 条候选能力 12 条增量 AC（AC-B1~B3、AC-E1~E4、AC-G1~G5）、异常流与错误码、与 MVP1 交互、第 12 周九列回填与 AI-01~08 |
| v0.2 | 2026-12-29 | 李昕彤 | 登记 `PAPER_NOT_PUBLISHED`（候选，待契约 v0.4 登记）：AC-B3 签名表 `markClosed` 错误码、第 6 节错误码汇总、AC-E4 异常流同步标注；区分 exam 对外 404 `PAPER_NOT_FOUND` 与内部端口 409 `PAPER_NOT_PUBLISHED` 场景 |
