# MVP2 迁移计划（mvp2-migration-plan）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.1（第 13 周汇总稿） |
| 状态 | 待评审（评审通过后作为 T13 执行闸门） |
| 日期 | 2026-12-23 |
| 主笔 / 汇总 | 周裔（qbank，迁移主笔）/ 李昕彤（组长，汇总） |
| 复核 | 孙宇萱（qbank 质量主责 / 验收与测试）、左恩东（人工边界）、钱斓轩（exam 下游消费方） |
| 依据 | `spec/mvp2-scope.md` v0.1、`adr/ADR-001`、`adr/ADR-004`、`adr/ADR-005`、`docs/database/schema.sql`、`docs/review/mvp2-task-boundaries.md`、Issue #106 评论（周裔初稿/修订稿、孙宇萱回归清单修订版、左恩东人工边界） |
| 关联任务 | T13（迁移任务，单独前置） |

> 红线：迁移任务 T13 必须有回滚，无回滚扣 0.5；迁移计划未评审通过不得启动 T14 起的业务开发。

---

## 1. 迁移目标与原则

1. **目标**：把 MVP1 已落地的 `docs/database/schema.sql`（8 张表：`questions / rubrics / papers / paper_items / answer_sheets / answer_items / grade_results / grade_publications`）演进到 MVP2 所需形态：快照一致性约束落地、qbank 内部接口冻结、qbank 持久层 JPA 迁移（ADR-005）；保证旧数据兼容、可回滚、MVP1 全量回归通过。
2. **schema 唯一来源**：`spring.jpa.hibernate.ddl-auto=none`，`docs/database/schema.sql` 是唯一建表来源，JPA 不得建表或改表（ADR-005 条款 2）。
3. **数据源唯一**：qbank JPA 与 P0 JDBC 地基共用同一数据源，不新建第二套连接池或第二数据库（ADR-005 条款 2）。
4. **profile 边界**：默认 / test 通过 YAML 条件文档排除 `DataSourceAutoConfiguration`、`HibernateJpaAutoConfiguration`、`DataJpaRepositoriesAutoConfiguration` 三项；`dev` / `demo` 不写排除项，恢复 JPA（ADR-005 条款 3.1）。
5. **不删表、不改列、新增字段可空**：MVP1 既有表与列不删除、不重命名；新增字段一律 `DEFAULT` / `NULL` 允许。
6. **一快照模型**：组卷时存基线快照，发布时冻结为正式快照（非两份），`CLOSED` 后仍保留；下游 exam / grading 只读快照，永不回源读 `questions` 最新内容（ADR-001 决策 2/3）。

## 2. 迁移变更项

| 编号 | 变更 | 类型 | 影响表 / 范围 | 是否破坏旧数据 | 对应 AC / ADR |
| --- | --- | --- | --- | --- | --- |
| M-1 | 快照一致性约束落地：`paper_items` 5 个快照列一致性校验 + `score` / `total_score` 核对；存量快照不追溯改写 | 校验 / 约束 | `paper_items` | 否（只增校验，不改存量） | AC-B1；坏点 #5（DDL 归属，归入本项） |
| M-2 | qbank 内部接口签名冻结：`markPublished` / `markClosed` / `findDuePapers` / `getPaperSnapshot` 签名表写入 `spec/mvp2-scope.md`（进程内端口，不写 `openapi.yaml`） | 接口契约 | 无（应用层） | 否 | AC-B3；ADR-004 |
| M-3 | qbank 侧 MVP2 新增字段：**无新增字段**（M-1 所需 5 个快照列已在 `docs/database/schema.sql` 的 `paper_items` 落地，本次不增列） | 无（不增列） | 无 | 否 | 迁移计划；AC-B1 |
| M-4 | qbank 持久层 JPA 迁移（ADR-005）：迁包 `com.exam.* → com.aiexam.modules.qbank.*`、profile 条件排除、`@Profile({"dev","demo"})` Bean 装配、默认 profile 无持久化骨架 | 应用层迁移 | qbank `src/main`、`application.yml`、测试 | 否（不建第二连接池、不建第二库） | ADR-005；`docs/review/mvp2-task-boundaries.md` §一 |

> 说明：MVP2 为「不写业务代码」的规划周，M-1~M-4 本周只写入文档作为待执行步骤，实际 DDL / 接口 / 代码变更在 T13 执行阶段完成；本迁移计划即「评审闸门」依据。

## 3. 迁移步骤（待评审通过后执行）

1. **备份留证**：迁移前 `mysqldump` 全量备份 `exam_system` 库，输出时间戳文件并留证（R-1）。
2. **迁移脚本**：新增 `V__13__xxx.sql` 版本迁移脚本（延续 Flyway 风格，编号从 13 起对齐 T13）；脚本头显式 `SET NAMES utf8mb4`；建库/建表统一 `utf8mb4_0900_ai_ci`（对应幻觉 #3/#4）。
3. **逐项执行 M-1 → M-2 → M-3 → M-4**，每步执行后跑对应 AC 的 DB 查询验证：
   - M-1：对存量 `paper_items` 跑快照一致性校验；再新建一张试卷验证 5 个快照列 + `score` + `total_score`（AC-B1）；
   - M-2：三方签字签名表落 `spec/mvp2-scope.md`，核对 `markPublished` 非 `DRAFT` 返回 409 `PAPER_NOT_DRAFT`、`markClosed` 幂等（AC-B3）；
   - M-4：按 ADR-005 完成 JPA 迁移与 profile 验证（默认 profile 无库启动、dev/demo 恢复 JPA、`com.exam.` 检索为 0 处）。
4. **旧数据兼容检查**：迁移后重跑 MVP1 种子数据（`seed-qbank.sql` / `seed-full.sql`），确认存量 `questions / rubrics / papers / paper_items` 可正常读取（C-1~C-4）。
5. **MVP1 回归**：按 §6 回归清单执行，P0/P1/P2 全部通过并留证据后，T13 方可关闭。

## 4. 回滚方案

- **脚本回滚**：每个迁移脚本配套 `UNDO` 语句（或 `V__13__xxx_undo.sql`），可单步回滚；按脚本逆序执行 UNDO。
- **JPA 迁移回滚**：删除 `AiExamApplication` 上的静态 `@SpringBootApplication(exclude=...)`，改为 YAML 条件文档；回滚即恢复静态排除——静态排除无法被 profile 恢复，这是迁移必须写明的回滚路径（ADR-005 条款 3.1）。
- **回滚触发条件**：任一步 AC 验证失败、旧数据读取异常、MVP1 回归任一 AC 失败。
- **回滚执行**：按脚本逆序执行 UNDO，恢复备份库，重新验证 MVP1 基线（R-2、R-3）。
- **回滚验收**：回滚后重跑 `module-01 AC-1~AC-4`，与迁移前结果一致（数据、状态、接口响应均一致）。

## 5. 旧数据兼容

| 检查项 | 验证动作 | 通过判据 |
| --- | --- | --- |
| C-1 存量表可读 | 迁移后 `SELECT` 存量 `questions / rubrics / papers / paper_items / answer_sheets / answer_items / grade_results / grade_publications` | 8 张表均正常读取，行数与迁移前一致 |
| C-2 存量快照不被改写 | 迁移后对比迁移前 `paper_items.*_snapshot` 的 `HEX()` 值 | 逐字段一致，无追溯改写 |
| C-3 新增字段可空 | 迁移后 `DESC` 检查新增列 | 新增列 `DEFAULT` / `NULL` 允许，非 `NOT NULL` 无默认 |
| C-4 seed 可重跑 | 迁移后重跑 `seed-qbank.sql` / `seed-full.sql` | 种子数据正常写入，无冲突报错 |

- 不删除、不重命名 MVP1 既有表与列；新增字段一律 `DEFAULT` / `NULL` 允许。
- 存量 `paper_items` 快照不因新增校验而被追溯改写。
- 排序规则统一 `utf8mb4_0900_ai_ci`，脚本头部显式 `SET NAMES utf8mb4`（对应幻觉 #3/#4）。

## 6. MVP1 回归清单（T13 验收视角）

> 依据孙宇萱《迁移后回归清单（修订版）》（Issue #106）。证据归档到 `docs/acceptance/evidence/`，按回归项编号命名。

### 6.1 qbank 模块（迁移主战场，P0）

| 回归项 | 对应 AC | 验证动作 | 通过判据 |
| --- | --- | --- | --- |
| Q-1 建题保存成功 | `module-01 AC-1` | 教师建一道 10 分简答题（2 个评分点各 5 分）并保存 | 返回成功，题目入库，状态 `DRAFT` 可流转 `ACTIVE` |
| Q-2 模糊评分点拦截 | `module-01 AC-2` | 评分点描述填「答出核心概念以及其他合理观点」保存 | 返回 409 `RUBRIC_DESCRIPTION_VAGUE`，不落库 |
| Q-3 分值不等拦截 | `module-01 AC-3` | 总分 10、评分点之和 8 保存 | 返回 409 `RUBRIC_SCORE_MISMATCH`，不落库 |
| Q-4 组卷 DRAFT + 总分汇总 | `module-01 AC-4` | 两道 `ACTIVE` 题（40 + 60）组卷保存 | 试卷 `DRAFT` 保存，总分 100，单题分值继承不可改，不设 `startAt/endAt` |
| Q-5 快照完整性 | 迁移 M-1 + `AC-B1` | 迁移后对存量 `paper_items` 跑快照一致性校验；再新建一张试卷 | 存量快照不被追溯改写；新建试卷 5 个快照列与原题逐字段一致，`total_score = Σ score` |

### 6.2 exam 模块（快照/接口下游消费方，P1）

| 回归项 | 对应 AC | 验证动作 | 通过判据 |
| --- | --- | --- | --- |
| E-1 发布考试 | `module-02 AC-1` | 发布一张 `DRAFT` 试卷（2 题、总分 100、`startAt<endAt`） | 状态 `PUBLISHED`，`publishedAt` 服务端时间 |
| E-2 发布校验 | `module-02 AC-8` | 分别用空卷 / 总分不一致 / 窗口非法发布 | 分别 409 `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` |
| E-3 读已发布试卷 | `module-02 AC-2` + ADR-001 | 迁移后学生进入已 `PUBLISHED` 考试 | 题干仍来自 `paper_items` 快照，不回源 `questions`；首次进入建 DRAFT 答卷 |
| E-4 交卷幂等 | `module-02 AC-4/5/6` + ADR-002 | 手动交卷 + 重复交卷 + 到点自动交卷；另测「手动 vs 自动并发到达」与「endAt 后请求兜底」 | 仅一次状态迁移，重复返回 409 `EXAM_ALREADY_SUBMITTED`，`submitType` 正确；手动/自动并发仅一次有效迁移，不产生第二份答卷；endAt 后请求按 ADR-002 §6 / architecture 6.3.8 兜底处理，不覆盖 `submittedAt` |
| E-5 窗口控制 | `module-02 AC-7` | 窗口外进入/保存/交卷 | 403 `EXAM_NOT_STARTED` / `EXAM_CLOSED`，不改答卷 |

### 6.3 grading 模块（快照/接口下游消费方，P1）

| 回归项 | 对应 AC | 验证动作 | 通过判据 |
| --- | --- | --- | --- |
| G-1 已交卷才可初评 | `module-03 AC-1` | 对 DRAFT / SUBMITTED 答卷分别触发初评 | 仅 SUBMITTED 可评分；DRAFT 返回 409 `ANSWER_NOT_SUBMITTED` |
| G-2 逐点评分 + 校验 | `module-03 AC-2/4/5` | 用替身模型跑正常 + 非法 + 超时三种响应 | 正常 `SUCCEEDED`；非法 502 `AI_OUTPUT_INVALID`；越界 502 `AI_SCORE_OUT_OF_RANGE`；超时 502 `AI_SERVICE_TIMEOUT` |
| G-3 复核与降级 | `module-03 AC-6/7/8` | 教师人工确认分 + 连续复核 + 边界值 | 确认分 `[0,题目分值]`，0/10 有效，-1/11/1.5 400 `INVALID_REVIEWED_SCORE`；AI 原值不变 |
| G-4 发布与隔离 | `module-03 AC-9/10/11/12` | 发布前/后查分 + 越权访问 | 发布前 403 `SCORE_NOT_PUBLISHED`；发布后本人可见、`finalScore` 由确认分汇总；越权 403 `FORBIDDEN` |
| G-5 幂等与迟到 | `module-03 AC-3/13` | 重复触发 + 复核后迟到 AI 响应 + 重复发布 | 成功结果复用；迟到 409 `AI_RESULT_DISCARDED`；重复发布 200 返回原 `publishedAt` |

### 6.4 横切项（P2）

| 回归项 | 依据 | 验证动作 | 通过判据 |
| --- | --- | --- | --- |
| X-1 排序规则一致性 | 幻觉 #3 | 迁移后新库重跑 schema 两次 | 无 3780 外键错误，建库建表显式 `utf8mb4_0900_ai_ci` |
| X-2 中文 seed 导入 | 幻觉 #4 | seed 脚本经 stdin 导入 | 中文完整写入无截断（脚本头含 `SET NAMES utf8mb4`） |
| X-3 错误码未越权 | contract v0.3 §6 | 抽查迁移相关错误码 | 新错误码均标「候选待登记」，不冒充已生效；旧错误码行为不变 |

### 6.5 回滚验收

| 步骤 | 动作 | 通过判据 |
| --- | --- | --- |
| R-1 备份留证 | 迁移前 `mysqldump` 全量备份，输出时间戳文件 | 备份文件存在且可恢复 |
| R-2 单步回滚 | 任一步 AC 验证失败时，按脚本逆序执行 UNDO | 回滚成功，无残留半成品 |
| R-3 回滚后基线一致 | 回滚后重跑 `module-01 AC-1~AC-4` | 与迁移前结果一致（数据、状态、接口响应均一致） |

### 6.6 通过门槛

- **P0（qbank）全部通过**：任何一条失败即视为迁移未通过，不得启动后续业务开发。
- **P1（exam/grading）全部通过**：证明快照/接口冻结未破坏下游消费方。
- **P2（横切）+ 回滚验收通过**：证明旧数据兼容与可回滚。
- **证据要求**：每条回归项留 curl 输出 / DB 查询结果 / 文档 diff，归档 `docs/acceptance/evidence/`，供验收方复现。

## 7. 责任与执行顺序

| 步骤 | 负责人 | 复查 / 评审 |
| --- | --- | --- |
| 备份与迁移脚本（M-1~M-4） | 周裔（qbank） | 孙宇萱（qbank 质量主责） |
| qbank 内部接口签名冻结 | 周裔 / 钱斓轩 / 李昕彤 三方签字 | 孙宇萱 |
| 旧数据兼容 + 回归清单执行 | 周裔 / 孙宇萱 | 李昕彤 |
| exam / grading 回归 | 钱斓轩 / 王麒博 | 李昕彤 / 左恩东 |
| 迁移计划评审与合并 | 李昕彤 | 全员评审 |

## 8. 变更记录

| 版本 | 日期 | 变更人 | 变更内容 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-23 | 周裔 / 李昕彤 | 汇总迁移变更 M-1~M-4、步骤、回滚、旧数据兼容与 MVP1 回归清单（含孙宇萱修订版回归清单与左恩东人工边界） |
