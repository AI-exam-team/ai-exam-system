# 第 14 周跨模块增量检查记录（初检）

| 项目 | 内容 |
| --- | --- |
| 版本 | v0.1（初检，待整改后更新） |
| 日期 | 2026-12-28 |
| 记录人 | 李昕彤（集成与契约） |
| 复核 | 王麒博（双周轮值） |
| 检查范围 | PR #111（T13，`docs/109-causalwill-T13`）、PR #112（T14，`feature/110-causalwill-T14`） |
| 依据 | `spec/mvp2-scope.md` AC-B1/AC-B3、`adr/ADR-004`、`adr/ADR-005`、`docs/review/mvp2-task-boundaries.md` |

## 五项检查

| 检查项 | PR #111（T13） | PR #112（T14） | 结论 |
| --- | --- | --- | --- |
| 1. 模块边界 | 仅新增 `docs/review/t13-migration-execution.md`，不涉及代码模块 | 13 个文件均在 `com.aiexam.modules.qbank.*` 下（含 qbank 内既有异常处理类） | T13 符合；T14 模块范围符合，但须说明为何修改既有 `QuestionExceptionHandler` |
| 2. 受保护路径 | 未改 `schema.sql`、`spec/`、`adr/`、`auth/**`、`pom.xml` | diff 未触碰上述路径；但 PR 描述声称 `pom.xml` 新增 `annotationProcessorPaths`，与 diff 不一致 | 文件范围符合；T14 需修正 PR 描述或补充说明 |
| 3. 跨模块契约与签字 | M-2 签名表：周裔、钱斓轩、李昕彤已在 #109 签署；未改 `spec/` | 同一签名表在 #110：钱斓轩、李昕彤已签，待周裔回复确认；未改 `spec/` | T13 签字闭环；T14 待周裔补 qbank 签字收口 |
| 4. 回归证据 | 记录称门禁“通过”，但 Q-4/Q-5 用 seed 数据写成 T4 组卷通过，违反已确认口径“T4 未实现标不适用”；文档内 `assets/...png` 在分支中缺失 | PR 声称 `mvn test` 20 个通过，但尚未由孙宇萱独立复跑并写入 `mvp2-regression-evidence.md` | **暂不通过**，需整改并补齐可复现证据 |
| 5. 幂等与并发 | 不涉及 | `markPublished`、`markClosed` 采用 `findById` 后 `save`，不是 `WHERE status=...` 条件更新，违反 AC-B3 与人工边界“禁止先查后写” | **阻塞**，T14 需改为条件更新并补测试 |

## 当前结论

- **初检结论：整改**。T13、T14 均未合并，暂不具备合入主干条件。
- **阻塞项（按顺序）**：
  1. T14：`markPublished` / `markClosed` 改为条件更新；修正 PR 描述中 `pom.xml` 与 spec 已同步的表述；周裔在 #110 补 qbank 签字。
  2. T13：修正 Q-4/Q-5 回归口径为“不适用/未实现”；补齐或改为可追溯的截图/命令证据；确认迁移脚本是否需入库。
- **复核安排**：T13/T14 由孙宇萱主审、王麒博双周轮值复核；左恩东抽查 T13 回滚与核对回归证据 AC 对照；上述整改完成后更新本记录并给出最终结论。
- **跨模块边界结论（待整改后确认）**：T13/T14 均未越界修改 exam / grading / auth / schema / spec / adr / pom；T16 后续只通过 `PaperLifecyclePort` / `PaperDueQueryPort` / `PaperQueryPort` 消费，exam 不直接写 `papers`。

## 变更记录

| 版本 | 日期 | 记录人 | 变更内容 |
| --- | --- | --- | --- |
| v0.1 | 2026-12-28 | 李昕彤 | 对 PR #111/#112 做合并前五项初检，记录 2 项阻塞与整改顺序 |
