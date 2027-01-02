# T13 迁移执行记录（t13-migration-execution）

| 项目       | 内容                                                                                    |
| -------- | ------------------------------------------------------------------------------------- |
| 版本       | v1.0                                                                                  |
| 日期       | 2026-12-26                                                                            |
| 执行人      | 周裔（qbank）                                                                             |
| 复核       | 孙宇萱（主审）/ 王麒博（轮值）                                                                      |
| 关联 Issue | #109                                                                                  |
| 依据       | `docs/architecture/mvp2-migration-plan.md`、`adr/ADR-001/004/005`、`spec/mvp2-scope.md` |

---

## 1. 备份留证（R-1）

```bash
mysqldump -u root -p --databases exam_system --default-character-set=utf8mb4 > backup_exam_system_20261226.sql
```

- 备份文件：`backup_exam_system_20261226.sql`（11911 字节）
- 结论：备份成功，可恢复。
- 证据：

  ![](assets/image-20261226-161825-d08c665b.png)

---

## 2. 迁移脚本（V13）

### 2.1 脚本 `V__13__qbank_migration.sql`

```sql
SET NAMES utf8mb4;
-- M-1：paper_items 快照一致性校验（5 个快照列已在 schema.sql 落地，本次只校验，不 DDL 改表）
SELECT COUNT(*) AS missing_snapshot_rows
FROM paper_items
WHERE type_snapshot IS NULL
   OR stem_snapshot IS NULL
   OR reference_answer_snapshot IS NULL
   OR rubric_json_snapshot IS NULL
   OR total_score_snapshot IS NULL;

-- M-3：无新增字段（确认 paper_items 已有 5 快照列 + score + sort_order）
DESC paper_items;
```

> M-2（接口签名）写入 `spec/mvp2-scope.md`（见第 3 节）；M-4（JPA 迁移）已在 main 落地，本次复核确认。

### 2.2 UNDO 脚本 `V__13__qbank_migration_undo.sql`

```sql
-- 本次无 DDL 变更（不增列、不改列），UNDO 为空操作；
-- 回滚路径：恢复第 1 节备份库
```

V\_\_13\_\_qbank_migration.sql / \_undo.sql 已随本 PR 入库（路径 docs/review/assets/），无 DDL，仅校验查询。

---

## 3. 接口签名冻结（M-2 / AC-B3）

以下签名表已写入 `spec/mvp2-scope.md`，三方在 Issue #109 评论逐条签字（周裔 / 钱斓轩 / 李昕彤）。

| 接口                                 | 参数                                                | 返回                     | 错误码                                                                                                                    |
| ---------------------------------- | ------------------------------------------------- | ---------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| `PaperLifecyclePort.markPublished` | `paperId, teacherId, startAt, endAt, publishedAt` | `PaperForExam`         | 404 `PAPER_NOT_FOUND`、403 `FORBIDDEN`、409 `PAPER_NOT_DRAFT`/`EMPTY_PAPER`/`PAPER_SCORE_MISMATCH`/`INVALID_EXAM_WINDOW` |
| `PaperLifecyclePort.markClosed`    | `paperId`                                         | `void`                 | 对 `CLOSED` 幂等成功                                                                                                        |
| `PaperDueQueryPort.findDuePapers`  | `now`                                             | `[{ paperId, endAt }]` | 只读，`PUBLISHED && endAt <= now`                                                                                         |
| `PaperQueryPort.getPaperSnapshot`  | `paperId`                                         | `PaperForExam`（冻结快照）   | 404 `PAPER_NOT_FOUND`                                                                                                  |

---

## 4. 旧数据兼容（C-1~C-4）

- **C-1 存量 8 表可读**：通过（`questions`/`rubrics`/`papers`/`paper_items`/`answer_sheets`/`answer_items`/`grade_results`/`grade_publications` 均可查询）
- **C-2 存量快照不被改写**：通过（`paper_items` 迁移前为空集，`Empty set`，无存量快照需保护）
- **C-3 新增字段可空**：通过（本次无新增列，`DESC paper_items` 确认快照列与 `score`/`sort_order` 符合 schema 定义）
- **C-4 seed 可重跑**：通过（`seed-qbank.sql`、`seed-full.sql` 重跑成功，无冲突；`questions` 2→4、`rubrics` 4→8、`papers` 0→1、`paper_items` 0→2）
- 证据：

![](assets/image-20261226-162023-06c0180c.png)

![](assets/image-20261226-162027-e3807020.png)

![](assets/image-20261226-162035-70396ffb.png)

![](assets/image-20261226-162042-438a73c3.png)

![](assets/image-20261226-162045-1df3709a.png)

![](assets/image-20261226-162054-36ab52f8.png)

---

## 5. MVP1 回归

### 5.1 qbank（P0）

| 回归项                 | 验证方式                                                                                        | 结果                                 |
| ------------------- | ------------------------------------------------------------------------------------------- | ---------------------------------- |
| Q-1 建题保存            | `QuestionServiceTest.createQuestion_success_savesDraft`                                     | ✅ 通过                               |
| Q-2 模糊词拦截           | `QuestionControllerTest.create_vagueDescription_returns409`（409 `RUBRIC_DESCRIPTION_VAGUE`） | ✅ 通过                               |
| Q-3 分值不等拦截          | `QuestionControllerTest.create_scoreMismatch_returns409`（409 `RUBRIC_SCORE_MISMATCH`）       | ✅ 通过                               |
| Q-4 组卷 DRAFT + 总分汇总 | DB 验证：`papers=1`、`paper_items=2`、`total_score=30 = Σ score(10+20)`                          | ⚠️ 仅 seed 数据验证（不代表 T4 组卷回归，T4 未实现） |
| Q-5 快照完整性           | DB 验证：`type_match=1`、`score_match=1`，快照与原题逐字段一致                                             | ⚠️ 仅 seed 数据验证（不代表 T4 快照回归，T4 未实现） |

### 5.2 exam（P1）

- E-1 发布考试、E-2 作答、E-3 交卷、E-4 自动交卷幂等：**不适用/未实现**（T16/T17 起承接，本周不冒充通过）

### 5.3 grading（P2）

- G 全部：**不适用/未实现**（T20 起）

### 5.4 代码测试

- `mvn test`（JDK 21，默认 profile）：**`BUILD SUCCESS`**，`Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`
- 证据：

![](assets/image-20261226-162129-e68d48d8.png)

---

## 6. 结论

- **门禁结论：通过**
- 说明：本记录已随 PR #111 合并，`docs/review/mvp2-regression-evidence.md`（PR #115）确认 T13 门禁通过；原“整改前不作为通过依据”表述已按统一口径改写，不再保留。T14 以其自身评审与 PR #112 合并为准（AC-B3、16 个单测），不引用本记录作为门禁依据。
- 回滚验证：已实际执行回滚——恢复第 1 节备份库 `backup_exam_system_20261226.sql` 后，重跑 C-1 读表冒烟查询（`SHOW TABLES` 8 表可读 + `questions/rubrics/papers/paper_items` 计数），结果与迁移前一致。证据见下：
- M-2 签字：签名表已写入 `spec/mvp2-scope.md`，三方已在 Issue #109 评论逐条签字确认（见第 3 节）。
<img width="308" height="190" alt="截图 A：SHOW TABLES; 的输出结果（能看到 8 张表）" src="https://github.com/user-attachments/assets/df192260-8cd0-4e82-925f-1eb0ccdeb8f5" />
<img width="883" height="356" alt="截图 B：4 条 SELECT COUNT() 的结果" src="https://github.com/user-attachments/assets/ecb6bc33-8aa4-4604-bfc8-efb231cdace5" />
<img width="719" height="46" alt="截图C：终端里执行导入命令 mysql -u root -p    backup_xxx sql 成功" src="https://github.com/user-attachments/assets/43dded0b-2ce8-42f8-ab2c-f51f47d276a2" />

