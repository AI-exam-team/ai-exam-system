# MVP2 Agent 上下文规则（mvp2-context-rules）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.1（第 14 周） |
| 状态 | 待评审（左恩东复核） |
| 日期 | 2026-12-28 |
| 主笔 | 李昕彤（组长 / 集成与契约） |
| 适用 | 第 14 周 T13（#109）、T14（#110）；T15 起沿用第一节通用规则，由对应负责人在 Issue 补充专属上下文 |
| 依据 | `spec/mvp2-scope.md`、`plans/mvp2-plan.md`、`docs/architecture/mvp2-migration-plan.md`、`docs/review/mvp2-task-boundaries.md`、`adr/ADR-001/004/005`、`CLAUDE.md`、`agent-rules.md` |

---

## 一、通用上下文包（每个任务新会话必带）

每个任务开新会话，不在旧会话中续做，首条提示固定引用：

```text
@spec/mvp2-scope.md @CLAUDE.md @docs/architecture/mvp2-migration-plan.md
```

并按任务补充：

- 本任务 Issue（T13 #109 / T14 #110）及其中的人工边界、验收标准；
- `docs/review/mvp2-task-boundaries.md` 中对应边界章节；
- 对应 ADR 与 `spec/mvp2-scope.md` 中绑定 AC；
- `docs/database/schema.sql`（只读，唯一建表来源，不得修改）。

### 通用硬规则

1. **一个任务一个新会话**；Agent 首轮先复述：任务编号与 AC、允许修改目录（白名单）、禁止修改文件、验收标准；人工确认后再动手。
2. **只改白名单**：`feature/issue-<N>-...` 或 `docs/issue-<N>-...` 分支上提交；不得直接改 `main`，不得夹带其他任务改动。
3. **禁止修改受保护路径**：`docs/database/schema.sql`、`spec/**`、`adr/**`、`com.aiexam.auth/**`、`pom.xml`（除本任务 Issue 明确授权）；跨模块契约变更先改 `spec/` / `adr/` 并评审，不在代码中硬改。
4. **不新增依赖**；技术栈固定 Vue 3、Java 21 / Spring Boot 4.1、MySQL 8、DeepSeek、JWT、Docker。
5. **错误码只用已登记项**；未登记项只能标“候选，待契约 v0.4 登记”，不得新造或冒充已生效；新增错误码先回写 `spec/mvp2-scope.md` §6。
6. **先测试后实现**；测试不得“mock 自己抛异常”；完成后 `git status` 逐文件核对，只保留白名单内文件。
7. **AI 幻觉黑名单（`CLAUDE.md`）**：按 pom/实际 JAR 核对类名（AI-01）；默认 / test 无库启动（AI-02）；库表统一 `utf8mb4_0900_ai_ci`、脚本头 `SET NAMES utf8mb4`（AI-03/04）；不猜测 Windows 安装参数（AI-05）；不假设 `gh` 可用（AI-06）；记录 JDK 21 / Maven 版本与命令（AI-07）。
8. **人工确认边界**：三方接口签字、迁移门禁结论、条件更新/幂等实现、测试独立复跑必须由人确认；Agent 结论不得代替评审。
9. **PR 必填**：关联 Issue、变更摘要、AI 使用说明（工具、用途、人工修改点）、测试证据（命令+结果+AC 对照）、风险与回滚。

---

## 二、T13 专属上下文（Issue #109）

### 必读

- `spec/mvp2-scope.md` AC-B1、AC-B3；
- `docs/architecture/mvp2-migration-plan.md` §3~§6；
- `docs/review/mvp2-task-boundaries.md` §一（迁移边界）；
- `adr/ADR-001-qbank-snapshot.md`、`adr/ADR-004-paper-lifecycle-write-path.md`、`adr/ADR-005`；
- `docs/database/schema.sql`、`docs/db-setup.md`。

### 允许写入

- 默认只写 `docs/review/t13-migration-execution.md`；
- 迁移脚本、证据图片等如需入库，先在 Issue #109 确认路径后再提交；
- 不改 `src/**`、`schema.sql`、`pom.xml`、`spec/**`、`adr/**`。

### 任务边界

1. 本周只做**执行与留证**；M-1 快照一致性校验代码归 T15 顺延。
2. 回归只跑 `main` 已落地基线（T1/T2/T3：`AuthIT`、qbank 测试及真实 MySQL seed/兼容/回滚）；E/G 与 T4 组卷未实现，记录如实写“不适用/未实现”，**不得用 seed 数据冒充 T4 组卷回归通过**。
3. 备份、迁移、回滚与门禁结论由人工执行并确认；Agent 可整理记录和核对命令，不得代填“通过”。
4. 记录中的命令、结果、截图或附件必须能在仓库或 PR 中追溯；文档内引用的本地图片路径不得悬空。
5. 门禁第 6 节未由评审确认前，不启动 T14。

---

## 三、T14 专属上下文（Issue #110）

### 必读

- `spec/mvp2-scope.md` AC-B3 签名表及 §6 异常流/错误码；
- `adr/ADR-004-paper-lifecycle-write-path.md`、`docs/architecture.md` §6.5.1；
- `docs/review/mvp2-task-boundaries.md` §二（并发边界）、§四（状态机边界）；
- `docs/database/schema.sql`；
- Issue #110 评论中的三方签字。

### 允许写入

- `src/main/java/com/aiexam/modules/qbank/**` 中四个端口、DTO/实体/仓储/服务/异常类；
- `src/test/java/com/aiexam/modules/qbank/**` 对应单测；
- 需改既有 qbank 文件（如异常处理）时，在 PR 说明必要性；
- 禁止改 `schema.sql`、`spec/**`、`adr/**`、`com.aiexam.auth/**`、`pom.xml`；
- 不做发布 Controller、不做 T15 快照一致性校验。

### 实现硬约束

1. **禁止先查后写**：`markPublished` 必须条件更新 `WHERE id=? AND status='DRAFT'`，影响 0 行返回 409 `PAPER_NOT_DRAFT`，失败保持 `DRAFT` 且不写窗口字段；`markClosed` 同样用条件更新（仅 `PUBLISHED → CLOSED`），已 `CLOSED` 幂等成功、不改字段。
2. `findDuePapers(now)` 只读，返回 `PUBLISHED && endAt <= now`（含零答卷试卷）；`getPaperSnapshot(paperId)` 只读，从 `paper_items` 冻结快照组装，不回源 `questions`，不存在返回 404 `PAPER_NOT_FOUND`。
3. 发布校验遵循 AC-B3：归属 403 `FORBIDDEN`、空卷 409 `EMPTY_PAPER`、总分不符 409 `PAPER_SCORE_MISMATCH`、窗口非法 409 `INVALID_EXAM_WINDOW`；不得新造未登记错误码。
4. 涉及 JPA 仓储的实现遵守 ADR-005：默认 / test profile 无库启动，`@Profile({"dev","demo"})` 装配持久化 Bean，不新建第二数据源/连接池。
5. exam 不得直接写 `papers` 表，只经 qbank 端口访问。
6. 单测使用 Mockito 单元测试覆盖成功路径、非 `DRAFT` 409、`markClosed` 幂等、404 与只读查询边界；测试命令与结果写入 PR 与回归证据。

---

## 四、人工确认清单（每次提交前核对）

- [ ] 已在本任务新会话中带上通用上下文包
- [ ] 改动只落在白名单目录，`git status` 无多余文件
- [ ] 未改受保护文件、未新增依赖、未引入 Non-Goals 能力
- [ ] 错误码均为已登记项；未登记项已先回写 spec 或明确标注候选
- [ ] 本任务人工边界（迁移 / 并发 / 状态机）已逐条对照
- [ ] 测试先于实现，命令与结果可复现
- [ ] PR 已写 AI 使用说明、测试证据与风险回滚
- [ ] 三方签字 / 门禁结论 / 独立复跑已由对应人工确认

## 五、变更记录

| 版本 | 日期 | 变更人 | 变更内容 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-28 | 李昕彤 | 建立 MVP2 通用 Agent 上下文包，补充 T13（执行留证/回归口径）与 T14（条件更新/端口边界）专属规则 |
