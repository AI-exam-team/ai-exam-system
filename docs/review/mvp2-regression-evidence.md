# MVP2 回归证据汇总（mvp2-regression-evidence）

| 项目  | 内容                                                                                                                    |
| --- | --------------------------------------------------------------------------------------------------------------------- |
| 汇总人 | 孙宇萱                                                                                                                   |
| 复核  | 左恩东（回归证据 AC 对照）                                                                                                       |
| 关联  | 第十四周 #108；T13 #109（已合并）、T14 #110（已通过，待合并）                                                                             |
| 依据  | `docs/architecture/mvp2-migration-plan.md` §6、`spec/mvp2-scope.md`（AC-B1/B3）、`docs/review/t13-migration-execution.md` |

---

## 汇总说明

- 本文件汇总本周（第十四周）已落地的**回归证据**，按任务拆分。
- 本周回归口径（12/25 已确认）：**只回归 `main` 已落地基线（T1/T2/T3：AuthIT、qbank 测试）+ 真实 MySQL 的 seed/兼容/回滚**；E/G 与 T4 组卷未实现，记录如实写"不适用/未实现"，不冒充通过。
- **当前进度**：T13 已通过并合并（PR #111）；T14 已通过评审（待合并），回归证据见「§2」。
- 证据格式遵循分工方案第四节：命令 + 通过数 + AC 对照 + 结论。

---

## 1. T13 迁移执行与 MVP1 回归（已通过，PR #111）

### 1.1 测试命令与结果

```bash
mvn test
# 环境：JDK 21，默认 profile
# 本地仓库：-Dmaven.repo.local=D:\maven\.m2\repository
```

- 结果：**`BUILD SUCCESS`**
- 通过数：**`Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`**

> 证据：`docs/review/t13-migration-execution.md` §5.4（截图 `image-20261226-162129-e68d48d8.png`）

### 1.2 回归项 × AC 对照

#### qbank（P0）——迁移主战场

| 回归项                 | 对应 AC            | 验证方式                                                                                        | 结果                                 |
| ------------------- | ---------------- | ------------------------------------------------------------------------------------------- | ---------------------------------- |
| Q-1 建题保存成功          | `module-01 AC-1` | `QuestionServiceTest.createQuestion_success_savesDraft`                                     | ✅ 通过                               |
| Q-2 模糊评分点拦截         | `module-01 AC-2` | `QuestionControllerTest.create_vagueDescription_returns409`（409 `RUBRIC_DESCRIPTION_VAGUE`） | ✅ 通过                               |
| Q-3 分值不等拦截          | `module-01 AC-3` | `QuestionControllerTest.create_scoreMismatch_returns409`（409 `RUBRIC_SCORE_MISMATCH`）       | ✅ 通过                               |
| Q-4 组卷 DRAFT + 总分汇总 | `module-01 AC-4` | DB 验证：`papers=1`、`paper_items=2`、`total_score=30 = Σ score(10+20)`                          | ⚠️ 仅 seed 数据验证（不代表 T4 组卷回归，T4 未实现） |
| Q-5 快照完整性           | 迁移 M-1 + `AC-B1` | DB 验证：`type_match=1`、`score_match=1`，快照与原题逐字段一致                                             | ⚠️ 仅 seed 数据验证（不代表 T4 快照回归，T4 未实现） |

#### exam（P1）

| 回归项        | 对应 AC            | 结果                   |
| ---------- | ---------------- | -------------------- |
| E-1 发布考试   | `module-02 AC-1` | 不适用/未实现（T16 起承接）     |
| E-2 作答     | `module-02 AC-*` | 不适用/未实现（T16/T17 起承接） |
| E-3 交卷     | `module-02 AC-*` | 不适用/未实现（T17/T18 起承接） |
| E-4 自动交卷幂等 | `module-02 AC-*` | 不适用/未实现（T19 起承接）     |

#### grading（P2）

| 回归项                       | 结果               |
| ------------------------- | ---------------- |
| G 全部（AI 初评 / 教师复核 / 成绩发布） | 不适用/未实现（T20 起承接） |

### 1.3 迁移执行证据（M-1~M-4）

| 编号  | 变更项                            | 结论               | 说明                                                             |
| --- | ------------------------------ | ---------------- | -------------------------------------------------------------- |
| M-1 | 快照一致性校验（`paper_items` 5 快照列）   | ✅ 通过             | 脚本只校验不 DDL；`SELECT COUNT(*)` 缺失快照行为 0                          |
| M-2 | 接口签名冻结（写 `spec/mvp2-scope.md`） | ✅ 通过             | 签名表已写入；三方（周裔/钱斓轩/李昕彤）已在 Issue #109 逐条签字                        |
| M-3 | 无新增字段                          | ✅ 通过             | `DESC paper_items` 确认 5 快照列 + `score` + `sort_order` 符合 schema |
| M-4 | JPA 迁移（ADR-005）                | ✅ 通过（已在 main 落地） | 本次复核确认，无代码变更                                                   |

### 1.4 旧数据兼容（C-1~C-4）

| 检查项          | 判据                                                                                                      | 结果       |
| ------------ | ------------------------------------------------------------------------------------------------------- | -------- |
| C-1 存量 8 表可读 | `questions/rubrics/papers/paper_items/answer_sheets/answer_items/grade_results/grade_publications` 均可查询 | ✅ 通过     |
| C-2 存量快照不被改写 | 迁移前 `paper_items` 为空集（`Empty set`），无存量快照需保护                                                             | ✅ 通过（空集） |
| C-3 新增字段可空   | 本次无新增列，`DESC paper_items` 符合 schema 定义                                                                  | ✅ 通过     |
| C-4 seed 可重跑 | `seed-qbank.sql`/`seed-full.sql` 重跑成功；`questions` 2→4、`rubrics` 4→8、`papers` 0→1、`paper_items` 0→2      | ✅ 通过     |

### 1.5 备份与回滚（R-1 / R-2 / R-3）

| 项            | 证据                                                                                        | 结果   |
| ------------ | ----------------------------------------------------------------------------------------- | ---- |
| R-1 备份留证     | `mysqldump` 全量备份 `backup_exam_system_20261226.sql`（11911 字节）                              | ✅ 通过 |
| R-2/R-3 回滚验证 | 恢复备份库后重跑 C-1 读表冒烟（`SHOW TABLES` 8 表可读 + `questions/rubrics/papers/paper_items` 计数），与迁移前一致 | ✅ 通过 |

> 证据：`docs/review/t13-migration-execution.md` §6（截图 A/B/C：`SHOW TABLES`、`SELECT COUNT(*)`×4、`mysql` 导入成功）

---

## 2. T14 qbank 内部接口（已通过，PR #112）

### 2.1 测试命令与结果

```bash
mvn test
# 环境：JDK 21，默认 profile
# 本地仓库：-Dmaven.repo.local=D:\maven\.m2\repository
```

- 结果：**`BUILD SUCCESS`**
- 通过数：**T13 回归 8 + T14 新增 16 = `Tests run: 24, Failures: 0, Errors: 0, Skipped: 0`**（以 PR #112 最终 CI/本地结果为准）
- 手动验证：`PaperLifecycleServiceTest` 单独运行，16 个测试全部通过

> 说明：T14 核心测试类 `PaperLifecycleServiceTest` 共 16 个 `@Test` 方法（Mockito 手动构造 Service，不启动 Spring 上下文，符合 ADR-005 §7）。

### 2.2 四端口实现 × AC-B3 对照

| 端口                                 | 签名                                                | 返回                     | 关键错误码/语义                                                                                                               | 结果   |
| ---------------------------------- | ------------------------------------------------- | ---------------------- | ---------------------------------------------------------------------------------------------------------------------- | ---- |
| `PaperLifecyclePort.markPublished` | `paperId, teacherId, startAt, endAt, publishedAt` | `PaperForExam`         | 404 `PAPER_NOT_FOUND`、403 `FORBIDDEN`、409 `PAPER_NOT_DRAFT`/`EMPTY_PAPER`/`PAPER_SCORE_MISMATCH`/`INVALID_EXAM_WINDOW` | ✅ 通过 |
| `PaperLifecyclePort.markClosed`    | `paperId`                                         | `void`                 | 404 `PAPER_NOT_FOUND`；已 `CLOSED` 幂等成功；非 `PUBLISHED` 409 `PAPER_NOT_PUBLISHED`（已登记）                                     | ✅ 通过 |
| `PaperDueQueryPort.findDuePapers`  | `now`                                             | `[{ paperId, endAt }]` | 只读；`PUBLISHED && endAt <= now`（含零答卷）                                                                                   | ✅ 通过 |
| `PaperQueryPort.getPaperSnapshot`  | `paperId`                                         | `PaperForExam`（冻结快照）   | 404 `PAPER_NOT_FOUND`；只读，不回源 `questions`                                                                               | ✅ 通过 |

### 2.3 单测覆盖清单（`PaperLifecycleServiceTest`，16 个用例）

| 用例                                                                   | 覆盖分支                                        | 结果   |
| -------------------------------------------------------------------- | ------------------------------------------- | ---- |
| `markPublished_success_returnsPaperForExam`                          | 发布成功：DRAFT→PUBLISHED，返回快照与窗口                | ✅ 通过 |
| `markPublished_notFound_throwsPAPER_NOT_FOUND`                       | 试卷不存在 → 404                                 | ✅ 通过 |
| `markPublished_notOwner_throwsForbidden`                             | 归属不符 → 403 FORBIDDEN                        | ✅ 通过 |
| `markPublished_alreadyPublished_throwsPAPER_NOT_DRAFT`               | 非 DRAFT 发布 → 409                            | ✅ 通过 |
| `markPublished_conditionUpdateAffectsZeroRows_throwsPAPER_NOT_DRAFT` | 并发/重复发布（条件更新 0 行）→ 409                      | ✅ 通过 |
| `markPublished_emptyItems_throwsEMPTY_PAPER`                         | 空卷 → 409 EMPTY_PAPER                        | ✅ 通过 |
| `markPublished_scoreMismatch_throwsPAPER_SCORE_MISMATCH`             | 总分不符 → 409                                  | ✅ 通过 |
| `markPublished_invalidWindow_throwsINVALID_EXAM_WINDOW`              | endAt≤startAt → 409                         | ✅ 通过 |
| `markPublished_endAtExpired_throwsINVALID_EXAM_WINDOW`               | endAt 已过 publishedAt → 409                  | ✅ 通过 |
| `markClosed_success_transitionsToClosed`                             | 关闭成功：PUBLISHED→CLOSED                       | ✅ 通过 |
| `markClosed_alreadyClosed_isIdempotent`                              | 已 CLOSED 幂等（不触发更新）                          | ✅ 通过 |
| `markClosed_draft_throwsPAPER_NOT_PUBLISHED`                         | DRAFT 不可关闭 → 409 `PAPER_NOT_PUBLISHED`（已登记） | ✅ 通过 |
| `markClosed_conditionUpdateAffectsZeroRows_isIdempotent`             | 并发关闭（0 行）幂等成功                               | ✅ 通过 |
| `findDuePapers_returnsOnlyPublishedAndDue`                           | 到期试卷枚举（含零答卷）                                | ✅ 通过 |
| `getPaperSnapshot_returnsFrozenItems`                                | 快照读取成功：从冻结 items 组装，不回源 questions           | ✅ 通过 |
| `getPaperSnapshot_notFound_throwsPAPER_NOT_FOUND`                    | 试卷不存在 → 404 `PAPER_NOT_FOUND`               | ✅ 通过 |


### 2.4 关键实现要点（AC-B3 / ADR-004 红线核对）

- ✅ **条件更新（禁止先查后写）**：`publishIfDraft` / `closeIfPublished` 均为 `UPDATE ... WHERE status=:draft/:published` 的条件更新，影响 0 行即并发兜底，符合 ADR-004。
- ✅ **`@Modifying(clearAutomatically=true, flushAutomatically=true)`**：条件更新后自动清理持久化上下文，避免脏检查发第二条无 WHERE 的 UPDATE。
- ✅ **避免脏检查回写**：`markPublished` 不再 `paper.setStatus(...)`，改用入参组装返回（`toPublishedPaperForExam`），杜绝受管实体的隐性 UPDATE。
- ✅ **时间窗口基准统一**：`INVALID_EXAM_WINDOW` 校验改用 `publishedAt` 作"当前时间"基准（`endAt.isAfter(publishedAt)`），消除双时钟源；并补齐 `publishedAt == null` 校验。
- ✅ **端口隔离**：`PaperLifecycleService` 以 `@Profile({"dev","demo"})` 限定，默认 profile 不加载；未暴露发布 Controller。
- ✅ **错误码已登记**：`markClosed` 对 DRAFT 抛 `PAPER_NOT_PUBLISHED`，该码已完成契约登记，三方签字已确认（见 Issue #110 评论）。

### 2.5 变更文件清单（PR #112）

| 文件                                                                           | 类型         | 说明                                                      |
| ---------------------------------------------------------------------------- | ---------- | ------------------------------------------------------- |
| `Paper.java` / `PaperItem.java`                                              | JPA 实体     | `papers` / `paper_items` 表映射，状态机 DRAFT→PUBLISHED→CLOSED |
| `PaperForExam.java` / `PaperDue.java`                                        | DTO/record | 跨模块只读 DTO + 到期查询结果                                      |
| `PaperLifecyclePort.java` / `PaperDueQueryPort.java` / `PaperQueryPort.java` | 端口接口       | 三个内部端口定义                                                |
| `PaperRepository.java` / `PaperItemRepository.java`                          | Repository | 条件更新 `publishIfDraft`/`closeIfPublished` + 只读查询         |
| `PaperLifecycleService.java`                                                 | 领域服务       | 四端口实现 + 校验链                                             |
| `PaperValidationException.java`                                              | 异常         | 业务异常（status + code）                                     |
| `QuestionExceptionHandler.java`                                              | 异常处理       | 新增 `PaperValidationException` 映射（独立方法）                  |
| `PaperLifecycleServiceTest.java`                                             | 测试         | 16 个 Mockito 单测                                         |

---

## 3. 结论

- **T13 门禁结论：通过**（第 6 节已回写"通过"，PR #111 已合并）。
- **T14 结论：通过**（PR #112 已通过评审；四个端口 + 16 个单测，条件更新/幂等/端口隔离符合 AC-B3 与 ADR-004）。
- 回归口径合规：已落地基线（T1/T2/T3）测试全部通过；E/G 与 T4 组卷如实标注"不适用/未实现"，未冒充通过。
