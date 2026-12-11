# qbank 内部接口冻结（第 11 周 T5–T7）

| 项目 | 内容 |
| --- | --- |
| 版本 | v1.2（评审中） |
| 日期 | 2026-12-11（v1.0 冻结稿 2026-12-05，v1.1 修订 2026-12-06） |
| 负责人 | 李昕彤（集成与契约） |
| 关联 Issue | #89（冻结 qbank 内部接口 v1.0，T5–T7） |
| 确认人 | 李昕彤（集成/契约）、周裔（qbank 对接人）、孙宇萱（qbank Reviewer）；钱斓轩（exam）待本 PR review 确认 |
| 依据 | `docs/architecture.md` §5.1 / §6.3.3 / §6.5 / §6.5.1；`adr/ADR-004`（已接受）；`adr/ADR-001`；`adr/ADR-002` |
| 状态 | **评审中**：v1.0 签名与行为于 2026-12-05 冻结；exam owner 确认后转「已冻结」并更新日期 |

> 变更记录：
> - v0.2 按钱斓轩评审补齐 `markClosed` 的 DRAFT 分支、`getPaperForExam` 的异常/可见性、类型包归属与空值语义；签字人加入孙宇萱。
> - v0.3 采纳「显式报错」方案：`markClosed` 对 DRAFT/其他状态抛 409 `PAPER_NOT_PUBLISHED`，新增错误码登记项。
> - v1.0 周裔、孙宇萱、李昕彤确认；签名与行为冻结，进入 T5–T7 实现。
> - v1.1 按 #90 评审修订：错误码在 `spec/contract-v0.1.md` §5 正式登记；`items` 空值语义对齐 contract §2.3；文档移入 `spec/qbank-api-v1.md`；移除评审人预填确认。
> - v1.2 按 2026-12-11 复审修订：状态改为「评审中」；补齐负责人与关联 Issue；修正错误码事实来源与 `PAPER_NOT_FOUND` 产生模块；同步调度器按试卷 try/catch。

## 1. 类型归属（exam 只依赖 `.api`）

**所有跨模块类型统一放在 `com.aiexam.modules.qbank.api`**：

- `PaperLifecyclePort`
- `PaperQueryPort`
- `PaperDueQueryPort`
- `PaperForExam`、`PaperItemForExam`、`DuePaper`
- `PaperStatus`
- `PaperException`（原 `PaperCommandException` 改名，查询端口也使用）

**红线**：exam 只允许 import `com.aiexam.modules.qbank.api`；不得 import `com.aiexam.modules.qbank.domain` 或直接访问 Mapper / 表。

## 2. 接口签名

```java
package com.aiexam.modules.qbank.api;

public interface PaperLifecyclePort {
    /** 发布：DRAFT → PUBLISHED，写窗口与 publishedAt，冻结基线快照。 */
    PaperForExam markPublished(
            String paperId,
            String teacherId,
            Instant startAt,
            Instant endAt,
            Instant publishedAt);

    /** 关闭：PUBLISHED → CLOSED；CLOSED 幂等；DRAFT/其他状态抛 409 PAPER_NOT_PUBLISHED。 */
    void markClosed(String paperId);
}

public interface PaperQueryPort {
    /** 只读：任意状态均返回；不存在抛 PAPER_NOT_FOUND。 */
    PaperForExam getPaperForExam(String paperId);
}

public interface PaperDueQueryPort {
    /** 只读：status=PUBLISHED 且 endAt <= now 的试卷，含零答卷试卷。 */
    List<DuePaper> findDuePapers(Instant now);
}
```

## 3. DTO 与空值语义

```java
public record PaperForExam(
        String paperId,
        String title,
        int totalScore,
        PaperStatus status,
        Instant startAt,
        Instant endAt,
        Instant publishedAt,
        String createdBy,
        List<PaperItemForExam> items) {
}

public record PaperItemForExam(
        String questionId,
        int order,
        int score,
        String type,
        String stem) {
}

public record DuePaper(String paperId, Instant endAt) {
}

public enum PaperStatus { DRAFT, PUBLISHED, CLOSED }
```

| 字段 | DRAFT | PUBLISHED / CLOSED |
| --- | --- | --- |
| `startAt` / `endAt` / `publishedAt` | 可空 | 非空 |
| `items` | 非 null，至少 1 项（contract §2.3） | 非 null，至少 1 项 |
| `createdBy` | 必填 | 必填 |
| 快照来源 | 基线快照 | 冻结的正式快照（ADR-001） |

- `PaperForExam` **不包含**参考答案、评分点；grading 用 `QuestionForGrading`。
- `createdBy` 只用于进程内归属校验，不返回学生端。
- `status` 使用 qbank 的 `PaperStatus`，exam 不另建同名枚举。

## 4. 行为契约

### 4.1 `markPublished`

qbank 内单事务完成：

| 校验 | 失败错误码 |
| --- | --- |
| 试卷不存在 | `PAPER_NOT_FOUND`（404） |
| `createdBy != teacherId` | `FORBIDDEN`（403） |
| `status != DRAFT` | `PAPER_NOT_DRAFT`（409） |
| `items` 为空 | `EMPTY_PAPER`（409） |
| `totalScore != Σ items.score` | `PAPER_SCORE_MISMATCH`（409） |
| `startAt >= endAt` 或发布时 `endAt` 已过期 | `INVALID_EXAM_WINDOW`（409） |

- `teacherId` 只取自 JWT subject，不接受请求体传入。
- `publishedAt` 由 exam 以服务端时间传入，qbank 写入。
- 成功后返回 `PaperForExam`（`status=PUBLISHED`，快照已冻结）。

### 4.2 `markClosed`

| 当前状态 | 行为 |
| --- | --- |
| `PUBLISHED` | 写 `CLOSED`，返回成功 |
| `CLOSED` | 幂等成功，不改字段 |
| `DRAFT` / 其他 | **抛 `PaperException(PAPER_NOT_PUBLISHED)`（409）**；不复用 `PAPER_NOT_DRAFT`，不改字段 |
| 试卷不存在 | `PaperException(PAPER_NOT_FOUND)`（404） |

> 选择显式报错的理由：`markClosed` 是状态机命令，DRAFT 属调用方编程错误；静默 no-op 会让调用方误以为关闭成功。`findDuePapers` 正常只返回 PUBLISHED，因此该错误只会在 bug 或脏数据时出现，应尽快暴露。
>
> **调度器要求**：exam 的自动交卷扫描必须按试卷 `try/catch`；单张试卷抛 `PAPER_NOT_PUBLISHED` 时记录日志并继续处理其他试卷，不得让一轮扫描整体失败。

### 4.3 `getPaperForExam`

- 返回**任意状态**的 `PaperForExam`：DRAFT 用基线快照，PUBLISHED / CLOSED 用冻结快照。
- `paperId` 不存在 → `PaperException(PAPER_NOT_FOUND)`。
- **port 不做学生可见性过滤**；由 exam 按 §6.3.3 映射：

| 试卷状态 | exam 对外返回 |
| --- | --- |
| `DRAFT` | 404 `PAPER_NOT_FOUND`（不泄露存在性） |
| `CLOSED` | 403 `EXAM_CLOSED` |
| `PUBLISHED` 且早于 `startAt` | 403 `EXAM_NOT_STARTED` |
| `PUBLISHED` 且到达/超过 `endAt` | 403 `EXAM_CLOSED` |
| `PUBLISHED` 且在窗口内 | 200 `ExamDetail` |

### 4.4 `findDuePapers`

- 只读返回 `status=PUBLISHED && endAt <= now`，含零答卷试卷。
- 不返回 DRAFT / CLOSED。

## 5. 错误与映射

- 统一抛 `PaperException(String code, String message)`；exam 映射为 HTTP 响应。
- 错误码：`PAPER_NOT_FOUND`、`FORBIDDEN`、`PAPER_NOT_DRAFT`、`EMPTY_PAPER`、`PAPER_SCORE_MISMATCH`、`INVALID_EXAM_WINDOW`、**`PAPER_NOT_PUBLISHED`（新增，仅 markClosed）**。
- **登记状态说明**：`PAPER_NOT_FOUND`、`PAPER_NOT_DRAFT`、`PAPER_NOT_PUBLISHED` 已在 `spec/contract-v0.1.md` §5 登记；错误码以 contract §5 为准，`architecture.md §5.1` 同步。
- `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` 及 `PAPER_NOT_DRAFT` / `PAPER_NOT_PUBLISHED` 由 qbank 在受控命令内产生、exam 映射为 HTTP；例外：`getPaperForExam` 对 `DRAFT` 试卷的可见性由 exam 直接映射为 404 `PAPER_NOT_FOUND`（不泄露存在性），不经过 qbank 异常。

## 6. 调用方与关闭顺序

| 调用方 | 使用接口 | 场景 |
| --- | --- | --- |
| exam T5 | `PaperLifecyclePort.markPublished` | 发布考试（AC-1 / AC-8） |
| exam T6 | `PaperQueryPort.getPaperForExam` | 进入考试、窗口校验、读取题目快照 |
| exam T7 | `PaperDueQueryPort.findDuePapers` + `PaperLifecyclePort.markClosed` | 到点自动交卷后关闭试卷 |
| grading | `ExamProgressQueryPort`（已冻结） | 不直接调用本组接口 |

**关闭顺序**：`markClosed` 必须在该试卷全部 `DRAFT` 答卷交卷成功后调用；任一份失败则本轮不关闭，下一轮重试（§6.3.8 / ADR-004 §4）。

## 7. 同步修订（已在本 PR 完成）

1. ✅ `spec/module-01-qbank.md` FR-5 已改为「qbank 实现受控命令，exam 调用」。
2. ✅ `docs/architecture.md §5.1` 已新增并登记 `PAPER_NOT_PUBLISHED`；§6.5.1 约束 2 已补 `FORBIDDEN` 与「qbank 产生、exam 映射」。
3. ✅ `spec/contract-v0.1.md` §5 已登记 `PAPER_NOT_FOUND` / `PAPER_NOT_DRAFT` / `PAPER_NOT_PUBLISHED`；`PAPER_NOT_FOUND` 产生模块为 qbank / exam（DRAFT 可见性映射），`PAPER_NOT_PUBLISHED` 仅用于 `markClosed` 的非 PUBLISHED/CLOSED 状态。
4. ✅ `spec/contract-v0.1.md` §5 已同步 `EMPTY_PAPER` / `PAPER_SCORE_MISMATCH` / `INVALID_EXAM_WINDOW` 的产生模块为 qbank（经 exam 返回）。
5. ✅ 本文件已从 `docs/qbank-interface-freeze.md` 移入 `spec/qbank-api-v1.md`，按契约文件走评审。

## 8. 确认记录

- [x] 类型全部在 `com.aiexam.modules.qbank.api`，exam 不依赖 qbank domain
- [x] `markClosed` 对 DRAFT/其他状态抛 409 `PAPER_NOT_PUBLISHED`；CLOSED 幂等
- [x] `getPaperForExam` 返回任意状态；不存在抛 `PAPER_NOT_FOUND`；exam 负责 DRAFT/CLOSED 映射
- [x] DTO 空值语义按 §3
- [x] 错误码以 `spec/contract-v0.1.md` §5 为准（`architecture §5.1` 同步），签名冻结

**已确认**：李昕彤 ✅　周裔 ✅　孙宇萱 ✅　日期 2026-12-05

**待确认**：钱斓轩（exam）——待本 PR 本人 review 后确认，不预填。
